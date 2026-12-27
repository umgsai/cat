package com.dianping.cat.network;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.DefaultComponentContext;
import com.dianping.cat.component.factory.CatComponentFactory;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.ConfigureProperty;
import com.dianping.cat.configuration.DefaultConfigureManager;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.configuration.model.entity.Domain;
import com.dianping.cat.configuration.model.entity.Server;
import com.dianping.cat.configuration.source.ServerConfigureSource;
import com.dianping.cat.message.CodecHandler;
import com.dianping.cat.message.internal.DefaultEvent;
import com.dianping.cat.message.internal.DefaultMessageTree;
import com.dianping.cat.message.pipeline.MessagePipeline;
import com.dianping.cat.status.MessageStatistics;
import com.sun.net.httpserver.HttpServer;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class ClientRouteDeliveryTest {
	private static final String IP = "127.0.0.1";
	private static final int TIMEOUT_MS = 5000;
	private final ComponentContext context = new DefaultComponentContext();
	private final Routes routes = new Routes();
	private ClientTransportManager manager;
	private MessagePipeline pipeline;
	private MessageStatistics statistics;

	@Before
	public void setUp() {
		context.registerFactory(new CatComponentFactory());
		context.registerComponent(ConfigureManager.class, routes);
		manager = context.lookup(ClientTransportManager.class);
		pipeline = context.lookup(MessagePipeline.class);
		statistics = context.lookup(MessageStatistics.class);
	}

	@After
	public void tearDown() {
		context.dispose();
	}

	@Test
	public void deliversTenDistinctMessagesOnlyToTheNewReceiver() throws Exception {
		try (ServerSocket second = receiver()) {
			try (ServerSocket first = receiver()) {
				routes.address = IP + ":" + first.getLocalPort();
				manager.start();
				try (Socket old = first.accept()) {
					DataInputStream input = stream(old);
					send(0);
					Assert.assertEquals(messageId(0), readId(input));
					publish(second);
					Assert.assertEquals("Unexpected extra frame on the retired route", -1, input.read());
				}
			}

			try (Socket current = second.accept()) {
				DataInputStream input = stream(current);
				for (int i = 1; i <= 10; i++) {
					send(i);
				}
				for (int i = 1; i <= 10; i++) {
					Assert.assertEquals(messageId(i), readId(input));
				}
				manager.stop();
				Assert.assertEquals("Duplicate frame after the tenth message", -1, input.read());
			}
			Assert.assertEquals(0, manager.getFailedConnectCount());
			Assert.assertEquals(11, statistics.getProduced());
			Assert.assertEquals(0, statistics.getOverflowed());
		}
	}

	@Test
	public void sendsPendingMessageOnceAfterAnOutage() throws Exception {
		try (ServerSocket second = receiver()) {
			try (ServerSocket first = receiver()) {
				routes.address = IP + ":" + first.getLocalPort();
				manager.start();
				try (Socket old = first.accept()) {
					send(0);
					Assert.assertEquals(messageId(0), readId(stream(old)));
				}
			}

			long deadline = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(TIMEOUT_MS);
			while (manager.getFailedConnectCount() == 0 && System.nanoTime() < deadline) {
				Thread.sleep(10);
			}
			Assert.assertTrue("Expected a failed reconnect", manager.getFailedConnectCount() > 0);
			Assert.assertTrue(manager.getActiveChannels().isEmpty());
			send(1);
			publish(second);
			try (Socket current = second.accept()) {
				DataInputStream input = stream(current);
				Assert.assertEquals(messageId(1), readId(input));
				send(2);
				Assert.assertEquals(messageId(2), readId(input));
				manager.stop();
				Assert.assertEquals(-1, input.read());
			}
			Assert.assertEquals(3, statistics.getProduced());
			Assert.assertEquals(0, context.lookup(MessageTransporter.class).getFailedWriteCount());
			System.out.printf("Route recovery: failed connects=%d, overflowed=%d%n",
			      manager.getFailedConnectCount(), statistics.getOverflowed());
			Assert.assertEquals(0, statistics.getOverflowed());
		}
	}

	private void publish(ServerSocket target) throws Exception {
		HttpServer router = HttpServer.create(new InetSocketAddress(IP, 0), 0);
		String response = "{routers=" + IP + ":" + target.getLocalPort() + ";}";
		router.createContext("/cat/s/router", exchange -> {
			try (exchange) {
				byte[] body = response.getBytes(StandardCharsets.UTF_8);
				exchange.sendResponseHeaders(200, body.length);
				exchange.getResponseBody().write(body);
			}
		});
		router.start();
		try {
			ClientConfig config = new ClientConfig().setDomain(new Domain().setName("orders"));
			config.addServer(new Server(IP).setHttpPort(router.getAddress().getPort()));
			ServerConfigureSource source = new ServerConfigureSource();
			source.enableLogging(context.lookup(Logger.class));
			routes.address = source.refresh(config).findProperty(ConfigureProperty.ROUTERS).getValue();
		} finally {
			router.stop(0);
		}
	}

	private ServerSocket receiver() throws IOException {
		ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName(IP));
		server.setSoTimeout(TIMEOUT_MS);
		return server;
	}

	private DataInputStream stream(Socket socket) throws IOException {
		socket.setSoTimeout(TIMEOUT_MS);
		return new DataInputStream(socket.getInputStream());
	}

	private String readId(DataInputStream input) throws IOException {
		int length = input.readInt();
		Assert.assertTrue("Invalid frame size: " + length, length > 0 && length < 65536);
		byte[] body = new byte[length];
		input.readFully(body);
		ByteBuf frame = Unpooled.buffer(length + 4);
		try {
			frame.writeInt(length).writeBytes(body);
			frame.readInt();
			return CodecHandler.decode(frame).getMessageId();
		} finally {
			frame.release();
		}
	}

	private String messageId(int sequence) {
		return "orders-7f000001-499538-" + sequence;
	}

	private void send(int sequence) {
		DefaultMessageTree tree = new DefaultMessageTree(null);
		tree.setDomain("orders");
		tree.setHostName("node");
		tree.setIpAddress(IP);
		tree.setMessageId(messageId(sequence));
		DefaultEvent event = new DefaultEvent("Cache", "lookup");
		event.setStatus("0");
		tree.setMessage(event);
		pipeline.headContext(tree).fireMessage(tree);
	}

	private static class Routes extends DefaultConfigureManager {
		private volatile String address;

		@Override
		public void initialize(ComponentContext ctx) {
			// The test triggers HTTP refresh explicitly instead of waiting for the one-minute timer.
		}

		@Override
		public String getProperty(String name, String defaultValue) {
			return switch (name) {
				case ConfigureProperty.ROUTERS -> address;
				case ConfigureProperty.RECONNECT_INTERVAL -> "20";
				case ConfigureProperty.EPOLL_ENABLED -> "false";
				default -> defaultValue;
			};
		}
	}
}
