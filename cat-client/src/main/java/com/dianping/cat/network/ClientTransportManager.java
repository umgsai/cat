package com.dianping.cat.network;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ThreadFactory;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Disposable;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.component.lifecycle.LogEnabled;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.ConfigureProperty;
import com.dianping.cat.configuration.model.entity.Server;
import com.dianping.cat.support.Splitters;
import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import io.netty.bootstrap.Bootstrap;
import io.netty.buffer.PooledByteBufAllocator;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.ChannelPipeline;
import io.netty.channel.epoll.EpollEventLoopGroup;
import io.netty.channel.epoll.EpollSocketChannel;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioSocketChannel;

import lombok.extern.slf4j.Slf4j;

// Component
@Slf4j
public class ClientTransportManager implements Initializable, LogEnabled, Disposable {
	// Inject
	private ConfigureManager configureManager;

	// Inject
	private MessageTransporter transporter;

	private Bootstrap bootstrap;

	private ChannelManager channelManager;

	private Logger logger;

	@Override
	public void enableLogging(Logger logger) {
		this.logger = logger;
	}

	// for test only
	List<Channel> getActiveChannels() {
		return transporter.getActiveChannels();
	}

	@Override
	public void initialize(ComponentContext ctx) {
		configureManager = ctx.lookup(ConfigureManager.class);
		transporter = ctx.lookup(MessageTransporter.class);

		bootstrap = makeBootstrap();
	}

	private boolean isEpollSupported() {
		boolean epollEnabled = configureManager.getBooleanProperty(ConfigureProperty.EPOLL_ENABLED, true);

		if (epollEnabled) {
			String os = System.getProperty("os.name");

			if (os != null) {
				return os.toLowerCase().startsWith("linux");
			}
		}

		return false;
	}

	private Bootstrap makeBootstrap() {
		Bootstrap bootstrap = new Bootstrap();
		ThreadFactory factory = new DaemonThreadFactory("Cat-" + getClass().getSimpleName());
		int workThreads = configureManager.getIntProperty(ConfigureProperty.NETWORK_WORKER_THREADS, 4);

		if (isEpollSupported()) {
			EpollEventLoopGroup worker = new EpollEventLoopGroup(workThreads, factory);

			bootstrap.group(worker).channel(EpollSocketChannel.class);
		} else {
			NioEventLoopGroup worker = new NioEventLoopGroup(workThreads, factory);

			bootstrap.group(worker).channel(NioSocketChannel.class);
		}

		bootstrap.handler(new ChannelInitializer<SocketChannel>() {
			@Override
			protected void initChannel(SocketChannel ch) throws Exception {
				ChannelPipeline pipeline = ch.pipeline();

				pipeline.addLast(transporter.getClass().getSimpleName(), transporter);
			}
		});

		bootstrap.option(ChannelOption.SO_REUSEADDR, true);
		bootstrap.option(ChannelOption.TCP_NODELAY, true);
		bootstrap.option(ChannelOption.SO_KEEPALIVE, true);
		bootstrap.option(ChannelOption.ALLOCATOR, PooledByteBufAllocator.DEFAULT);

		return bootstrap;
	}

	int getFailedConnectCount() {
		return channelManager.failedConnects;
	}

	public synchronized void start() {
		if (channelManager == null) {
			channelManager = new ChannelManager();
			Threads.forGroup("Cat").start(channelManager);
			Threads.forGroup("Cat").start(transporter);
		}
	}

	public synchronized void stop() {
		if (channelManager != null) {
			channelManager.shutdown();
			transporter.shutdown();
		}
		bootstrap.config().group().shutdownGracefully();
	}

	@Override
	public void dispose() {
		stop();
	}

	private class ChannelManager implements Task {
		private Channel current;

		private volatile int failedConnects;

		private LogLimiter limiter = new LogLimiter(1);

		private AtomicBoolean enabled = new AtomicBoolean(true);

		private CountDownLatch latch = new CountDownLatch(1);

		private Channel connect(InetSocketAddress endpoint) {
			ChannelFuture future = bootstrap.connect(endpoint);
			if (future.awaitUninterruptibly(100, TimeUnit.MILLISECONDS) && future.isSuccess()) {
				limiter.reset();
				return future.channel();
			}

			// A late connection must not join the transport after another endpoint won.
			future.channel().close();
			failedConnects++;
			if (limiter.isEligible()) {
				logger.warn("Unable to connect to CAT server %s, times: %s", endpoint, limiter.getCurrent());
			}
			return null;
		}

		private List<InetSocketAddress> getEndpoints() {
			List<InetSocketAddress> endpoints = new ArrayList<InetSocketAddress>();
			String routes = configureManager.getProperty(ConfigureProperty.ROUTERS, null);

			if (routes != null) {
				List<String> servers = Splitters.by(';').trim().noEmptyItem().split(routes);

				for (String server : servers) {
					try {
						List<String> parts = Splitters.by(':').trim().split(server);
						String ip = parts.isEmpty() ? "" : parts.get(0);
						String port = parts.size() > 1 ? parts.get(1) : "2280";

						endpoints.add(new InetSocketAddress(ip, Integer.parseInt(port)));
					} catch (Exception e) {
						log.warn("ChannelManager.getEndpoints failed.", e);
					}
				}
			} else {
				for (Server server : configureManager.getServers()) {
					endpoints.add(new InetSocketAddress(server.getIp(), server.getPort()));
				}
			}

			return endpoints;
		}

		@Override
		public String getName() {
			return getClass().getSimpleName();
		}

		private void refresh() {
			List<InetSocketAddress> endpoints = getEndpoints();
			if (endpoints.isEmpty()) {
				// Keep a working connection when the router temporarily returns no addresses.
				return;
			}

			// Retry higher-priority addresses first, then reuse the live connection.
			for (InetSocketAddress endpoint : endpoints) {
				if (!enabled.get()) {
					return;
				}
				if (current != null && current.isActive() && endpoint.equals(current.remoteAddress())) {
					return;
				}

				Channel next = connect(endpoint);
				if (next != null) {
					if (current != null) {
						current.close();
					}
					current = next;
					return;
				}
			}

			if (current != null) {
				current.close();
				current = null;
			}
		}

		@Override
		public void run() {
			long lastCheckTime = 0;
			long checkInterval = configureManager.getLongProperty(ConfigureProperty.RECONNECT_INTERVAL, 2000L);

			try {
				while (enabled.get()) {
					long now = System.currentTimeMillis();

					if (now - lastCheckTime >= checkInterval) {
						refresh();

						lastCheckTime = now;
					}

					TimeUnit.MILLISECONDS.sleep(10);
				}
			} catch (InterruptedException e) {
				log.warn("ChannelManager.run interrupted.", e);
			} finally {
				latch.countDown();
			}
		}

		@Override
		public void shutdown() {
			enabled.set(false);

			try {
				latch.await();
			} catch (InterruptedException e) {
				log.warn("ChannelManager.shutdown interrupted.", e);
			}
		}
	}

	private static class LogLimiter {
		private int previousThreshold;

		private int lastThreshold;

		private int current;

		private int watermark;

		public LogLimiter(int watermark) {
			this.watermark = watermark;

			reset();
		}

		public int getCurrent() {
			return current;
		}

		public boolean isEligible() {
			int total = lastThreshold + previousThreshold;

			current++;

			if (current >= total) {
				previousThreshold = lastThreshold;
				lastThreshold = total;

				return current > watermark;
			} else {
				return false;
			}
		}

		public void reset() {
			previousThreshold = 0;
			lastThreshold = 1;
		}
	}
}
