package com.dianping.cat.message.codec;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.Test;

import com.dianping.cat.message.CodecHandler;
import com.dianping.cat.message.Metric;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageTree;

import io.netty.buffer.Unpooled;

import static org.junit.Assert.*;

// Run after lib/java verify. The two clients have the same Maven coordinates and must run in separate JVMs.
public class JavaClientProtocolIT {
	private static final Path CAPTURES = Path.of("../lib/java/target/it/consumer/target");

	@Test
	public void decodesHttpSuccessAndFailure() throws IOException {
		MessageTree success = decode("orders");
		assertEquals("boot-http", success.getDomain());
		assertEquals("URL", success.getMessage().getType());
		assertEquals("/orders", success.getMessage().getName());
		assertEquals("0", success.getMessage().getStatus());
		assertTrue(success.getEvents().stream().anyMatch(e -> "URL.Method".equals(e.getName())
		      && e.getData().toString().contains("GET /orders")));

		MessageTree failed = decode("failure");
		assertEquals("/failure", failed.getMessage().getName());
		assertNotEquals(success.getMessageId(), failed.getMessageId());
		assertNotEquals("0", failed.getMessage().getStatus());
		assertTrue(failed.getEvents().stream().anyMatch(e -> "ERROR".equals(e.getStatus())
		      && e.getData().toString().contains("order failed")));
	}

	@Test
	public void keepsTraceAndAllThreeExceptionEvents() throws IOException {
		MessageTree tree = decode("logs");
		assertEquals("telemetry", tree.getDomain());
		assertEquals("root-123", tree.getRootMessageId());
		assertEquals("parent-456", tree.getParentMessageId());
		Transaction root = (Transaction) tree.getMessage();
		assertEquals("log-errors", root.getName());
		assertEquals(3, root.getChildren().size());
		assertEquals(3, tree.getEvents().size());
		String[] messages = {"reload4j", "log4j2", "logback"};
		for (int i = 0; i < messages.length; i++) {
			var event = tree.getEvents().get(i);
			assertSame(event, root.getChildren().get(i));
			assertEquals("java.lang.IllegalStateException", event.getName());
			assertEquals("ERROR", event.getStatus());
			assertTrue(event.getData().toString().startsWith(messages[i] + " java.lang.IllegalStateException:"));
		}
	}

	@Test
	public void decodesMetricWindowsWithoutLosingTags() throws IOException {
		MessageTree tree = decode("metrics");
		Map<String, Metric> metrics = tree.getMetrics().stream().collect(Collectors.toMap(Metric::getName, m -> m));
		assertEquals(6, metrics.size());
		assertMetric(metrics.get("orders"), Metric.Kind.COUNT, 5, 0, "");
		assertMetric(metrics.get("latency"), Metric.Kind.DURATION, 2, 21, "");
		assertMetric(metrics.get("latency.slowCount"), Metric.Kind.COUNT, 1, 0, "");
		assertMetric(metrics.get("zero"), Metric.Kind.DURATION, 1, 0, "");
		assertMetric(metrics.get("tagged"), Metric.Kind.COUNT, 6, 0, "route=checkout&zone=east");
		assertMetric(metrics.get("taggedTime"), Metric.Kind.DURATION, 2, 19, "zone=west");
	}

	private void assertMetric(Metric metric, Metric.Kind kind, int count, long duration, String tags) {
		assertEquals(kind, metric.getKind());
		assertEquals(count, metric.getCount());
		assertEquals(duration, metric.getDuration());
		assertEquals(tags, ((DecodedMetric) metric).getTags());
		assertTrue(metric.getTimestamp() > 0);
	}

	private MessageTree decode(String name) throws IOException {
		var frame = Unpooled.wrappedBuffer(Files.readAllBytes(CAPTURES.resolve(name + ".nt1")));
		try {
			int size = frame.readInt();
			assertEquals(size, frame.readableBytes());
			MessageTree tree = CodecHandler.decode(frame);
			assertFalse(frame.isReadable());
			assertFalse(tree.getMessageId().isBlank());
			return tree;
		} finally {
			frame.release();
		}
	}
}
