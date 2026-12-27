package com.dianping.cat.network;

import java.io.IOException;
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
	private List<Integer> m_ports = new ArrayList<>();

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
	public void testReconfigure() throws Exception {
		ClientTransportManager manager = componentContext().lookup(ClientTransportManager.class);
		int[] ports = allocatePorts(3);
		Server s1 = new Server(ports[0]);
		Server s2 = new Server(ports[1]);
		Server s3 = new Server(ports[2]);

		s1.start();
		s2.start();
		s3.start();
		manager.start();

		// lowest port is in and it wins
		s1.on();
		s1.matches(manager);

		// the lowest is the first, then it wins
		s2.on();
		s3.on();
		s1.matches(manager);

		// lowest is stopped, so the second wins
		s1.stop();
		s2.matches(manager);

		// lowest is started and back, so it wins
		s1.start();
		s1.matches(manager);
		
		// lowest is removed, then the second is the first and it wins
		s1.off();
		s2.matches(manager);

		// second is removed, then the third is the first and it wins
		s2.off();
		s3.matches(manager);
	}

	private int[] allocatePorts(int count) throws IOException {
		List<ServerSocket> sockets = new ArrayList<>();
		List<Integer> ports = new ArrayList<>();

		try {
			for (int i = 0; i < count; i++) {
				ServerSocket socket = new ServerSocket(0);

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

				for (int port : m_ports) {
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
		private int m_port;

		private ServerBootstrap m_bootstrap;

		public Server(int port) {
			m_port = port;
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

				List<Channel> channels = manager.getActiveChannels();

				if (!channels.isEmpty()) {
					Channel first = channels.get(0);

					remote = (InetSocketAddress) first.remoteAddress();
				} else {
					remote = null;
				}
			} while (times-- > 0 && (remote == null || m_port != remote.getPort()));

			if (remote != null) {
				if (remote.getPort() != m_port) {
					Assert.fail(String.format("Expect connection to %s, but was %s", m_port, remote.getPort()));
				}
			} else {
				Assert.fail(String.format("Expected connection to %s, but no active channels there!", m_port));
			}
		}

		// Refresh is left to the manager's own timer (RECONNECT_INTERVAL=5ms).
		// Calling manager.refresh() from the test thread races with the timer thread
		// and may open duplicate connections.
		public void off() {
			m_ports.remove((Integer) m_port);
		}

		public void on() {
			m_ports.add(m_port);
			Collections.sort(m_ports);
		}

		public void start() throws InterruptedException {
			m_bootstrap = makeBootstrap();
			m_bootstrap.bind(m_port).sync();
		}

		public void stop() {
			m_bootstrap.config().group().shutdownGracefully();
			m_bootstrap.config().childGroup().shutdownGracefully();
		}
	}
}
