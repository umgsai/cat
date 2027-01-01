package com.dianping.cat.network;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.dianping.cat.CatClientTestSupport;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.ConfigureProperty;
import com.dianping.cat.configuration.DefaultConfigureManager;
import com.dianping.cat.message.internal.ByteBufQueue;
import com.dianping.cat.message.internal.DefaultByteBufQueue;

import io.netty.bootstrap.ServerBootstrap;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.ChannelInitializer;
import io.netty.channel.ChannelOption;
import io.netty.channel.nio.NioEventLoopGroup;
import io.netty.channel.socket.SocketChannel;
import io.netty.channel.socket.nio.NioServerSocketChannel;

public class ClientTransportManagerTest extends CatClientTestSupport {
	private volatile List<Integer> ports = List.of();

	@Test(timeout = 5000)
	public void shutdownReleasesDisconnectedFrames() throws Exception {
		DefaultByteBufQueue queue = new DefaultByteBufQueue();
		queue.initialize(componentContext());
		componentContext().registerComponent(ByteBufQueue.class, queue);
		MessageTransporter transporter = new MessageTransporter();
		transporter.initialize(componentContext());
		ByteBuf pending = Unpooled.buffer(1).writeByte(1);
		ByteBuf queued = Unpooled.buffer(1).writeByte(2);
		Assert.assertTrue(queue.offer(pending));
		Assert.assertTrue(queue.offer(queued));

		Thread worker = new Thread(transporter::run);
		worker.start();
		transporter.shutdown();
		worker.join();
		Assert.assertEquals(0, pending.refCnt());
		queue.dispose();
		Assert.assertEquals(0, queued.refCnt());
		Assert.assertFalse(queue.offer(Unpooled.EMPTY_BUFFER));
	}

	@Before
	public void before() {
		componentContext().registerComponent(ConfigureManager.class, new MockConfigureManager());
	}

	@Test
	public void replacesFallbackWhenItsUnreachablePrimaryIsRemoved() throws Exception {
		ClientTransportManager manager = componentContext().lookup(ClientTransportManager.class);
		int[] ports = allocatePorts(3);
		Server fallback = new Server(ports[1]);
		Server replacement = new Server(ports[2]);

		try {
			fallback.start();
			replacement.start();
			this.ports = List.of(ports[0], ports[1]); // The primary has no listener.
			manager.start();
			fallback.matches(manager);

			Assert.assertTrue(manager.getFailedConnectCount() > 0);
			this.ports = List.of(ports[2]);
			replacement.matches(manager);
		} finally {
			manager.stop();
			fallback.stop();
			replacement.stop();
		}
	}

	@Test
	public void testReconfigure() throws Exception {
		ClientTransportManager manager = componentContext().lookup(ClientTransportManager.class);
		int[] ports = allocatePorts(3);
		Server s1 = new Server(ports[0]);
		Server s2 = new Server(ports[1]);
		Server s3 = new Server(ports[2]);

		try {
			s1.start();
			s2.start();
			s3.start();
			this.ports = List.of(ports[0]);
			manager.start();
			s1.matches(manager);

			this.ports = List.of(ports[0], ports[1], ports[2]);
			s1.matches(manager);
			s1.stop();
			s2.matches(manager);
			s1.start();
			s1.matches(manager);

			this.ports = List.of(ports[1], ports[2]);
			s2.matches(manager);
			this.ports = List.of(ports[2]);
			s3.matches(manager);
		} finally {
			manager.stop();
			s1.stop();
			s2.stop();
			s3.stop();
		}
	}

	private int[] allocatePorts(int count) throws IOException {
		List<ServerSocket> sockets = new ArrayList<>();
		List<Integer> ports = new ArrayList<>();

		try {
			for (int i = 0; i < count; i++) {
				ServerSocket socket = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"));

				sockets.add(socket);
				ports.add(socket.getLocalPort());
			}
		} finally {
			for (ServerSocket socket : sockets) {
				socket.close();
			}
		}

		Collections.sort(ports);

		int[] result = new int[count];

		for (int i = 0; i < count; i++) {
			result[i] = ports.get(i);
		}

		return result;
	}

	private class MockConfigureManager extends DefaultConfigureManager {
		@Override
		public String getProperty(String name, String defaultValue) {
			if (ConfigureProperty.ROUTERS.equals(name)) {
				StringBuilder sb = new StringBuilder();

				for (int port : ports) {
					sb.append("127.0.0.1").append(':').append(port).append(';');
				}

				return sb.toString();
			} else if (ConfigureProperty.RECONNECT_INTERVAL.equals(name)) {
				return "5"; // 5 ms
			}

			return super.getProperty(name, defaultValue);
		}
	}

	private class Server {
		private int port;

		private ServerBootstrap bootstrap;

		public Server(int port) {
			this.port = port;
		}

		private ServerBootstrap makeBootstrap() {
			ServerBootstrap bootstrap = new ServerBootstrap();

			bootstrap.group(new NioEventLoopGroup(3)).channel(NioServerSocketChannel.class);
			bootstrap.childHandler(new ChannelInitializer<SocketChannel>() {
				@Override
				protected void initChannel(SocketChannel ch) throws Exception {
				}
			});

			bootstrap.childOption(ChannelOption.SO_REUSEADDR, true);
			bootstrap.childOption(ChannelOption.TCP_NODELAY, true);
			bootstrap.childOption(ChannelOption.SO_KEEPALIVE, true);

			return bootstrap;
		}

		public void matches(ClientTransportManager manager) throws InterruptedException {
			InetSocketAddress remote = null;
			int times = 400;

			do {
				TimeUnit.MILLISECONDS.sleep(5);

				remote = null;
				for (Channel channel : manager.getActiveChannels()) {
					remote = (InetSocketAddress) channel.remoteAddress();
					break;
				}
			} while (times-- > 0 && (remote == null || port != remote.getPort()));

			if (remote != null) {
				if (remote.getPort() != port) {
					Assert.fail(String.format("Expect connection to %s, but was %s", port, remote.getPort()));
				}
			} else {
				Assert.fail(String.format("Expected connection to %s, but no active channels there!", port));
			}
		}

		public void start() throws InterruptedException {
			bootstrap = makeBootstrap();
			bootstrap.bind("127.0.0.1", port).sync();
		}

		public void stop() {
			if (bootstrap != null) {
				bootstrap.config().group().shutdownGracefully(0, 2, TimeUnit.SECONDS).syncUninterruptibly();
				bootstrap = null;
			}
		}
	}
}
