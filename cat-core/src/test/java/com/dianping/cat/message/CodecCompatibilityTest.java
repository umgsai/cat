package com.dianping.cat.message;

import java.nio.charset.StandardCharsets;
import java.util.HexFormat;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.message.spi.MessageTree;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class CodecCompatibilityTest {
	private static final String HEADER = "PT1\tshop\tnode\t127.0.0.1\tmain\t42\tworker\tshop-7f000001-482155-7\tparent\troot\t\n";
	private static final String START = "t2025-01-02 03:04:05.006\tURL\t/orders/101\t\n";
	private static final String END = "T2025-01-02 03:04:05.036\tURL\t/orders/101\tERROR\t30123us\t\t\n";
	private static final long TIMESTAMP = 1735758245006L; // 2025-01-02 03:04:05.006 GMT+8

	@Test
	public void plainTextPreservesTraceAndEscapedData() {
		String body = HEADER + START
		      + "E2025-01-02 03:04:05.006\tException\tOrderException\tERROR\t订单\\t42\\nline\\\\end\t\n" + END;

		assertFailedOrder(decode(body.getBytes(StandardCharsets.UTF_8)), "订单\t42\nline\\end");
	}

	@Test
	public void nativePreservesTraceAndMicroseconds() {
		// Fixed NT1 header, transaction start, exception and transaction end. Keep independent of the encoder.
		byte[] body = HexFormat.of().parseHex("4e54310473686f70046e6f6465093132372e302e302e31"
		      + "046d61696e02343206776f726b65721673686f702d37663030303030312d3438323135352d3706706172656e7404726f6f7400"
		      + "748ed9839ac2320355524c0b2f6f72646572732f313031"
		      + "458ed9839ac23209457863657074696f6e0e4f72646572457863657074696f6e054552524f5206e8aea2e58d95"
		      + "54054552524f5200abeb01");

		assertFailedOrder(decode(body), "订单");
	}

	@Test
	public void malformedNativeMetricDoesNotDiscardFollowingMetrics() {
		// NT1 header, invalid count, incomplete tagged duration and a valid count.
		byte[] body = HexFormat.of().parseHex("4e54310473686f70046e6f6465093132372e302e302e31"
		      + "046d61696e02343206776f726b65721673686f702d37663030303030312d3438323135352d3706706172656e7404726f6f7400"
		      + "4d01000362616401430178"
		      + "4d0100036261640254440131"
		      + "4d0100026f6b01430135");
		MessageTree tree = decode(body);

		Assert.assertEquals(1, tree.getMetrics().size());
		Assert.assertEquals("ok", tree.getMetrics().get(0).getName());
		Assert.assertEquals(5, tree.getMetrics().get(0).getCount());
	}

	@Test
	public void nativeMetricBagSeparatesSumAndDuration() {
		byte[] body = HexFormat.of().parseHex("4e4d310473686f70046e6f6465093132372e302e302e3102"
		      + "8ed9839ac23206616d6f756e740353554d02808080808080c0944000"
		      + "8ed9839ac232076c6174656e6379084455524154494f4e0300de02");
		MessageTree tree = decode(body);

		Assert.assertEquals("shop", tree.getDomain());
		Assert.assertEquals("127.0.0.1", tree.getIpAddress());
		Assert.assertEquals(2, tree.getMetrics().size());
		Metric amount = tree.getMetrics().get(0);
		Metric latency = tree.getMetrics().get(1);

		Assert.assertEquals(TIMESTAMP, amount.getTimestamp());
		Assert.assertEquals("amount", amount.getName());
		Assert.assertEquals(Metric.Kind.SUM, amount.getKind());
		Assert.assertEquals(2, amount.getCount());
		Assert.assertEquals(12.5, amount.getSum(), 0);
		Assert.assertEquals("latency", latency.getName());
		Assert.assertEquals(Metric.Kind.DURATION, latency.getKind());
		Assert.assertEquals(3, latency.getCount());
		Assert.assertEquals(350, latency.getDuration());
	}

	@Test
	public void truncationRestoresOnlyRootDuration() {
		String body = HEADER + START
		      + "A2025-01-02 03:04:05.006\tSQL\tfindOrder\t0\t3123us\t\t\n"
		      + "E2025-01-02 03:04:05.036\tTruncatedTransaction\tTotalDuration\t0\t120000\t\n" + END;
		MessageTree tree = decode(body.getBytes(StandardCharsets.UTF_8));
		Transaction root = (Transaction) tree.getMessage();

		Assert.assertEquals(120, root.getDurationInMillis());
		Assert.assertEquals(120, tree.getTransactions().get(0).getDurationInMillis());
		Assert.assertEquals(3123, tree.getTransactions().get(1).getDurationInMicros());
	}

	@Test
	public void malformedTruncationKeepsOriginalDuration() {
		String body = HEADER + START
		      + "E2025-01-02 03:04:05.036\tTruncatedTransaction\tTotalDuration\t0\tinvalid\t\n" + END;
		Transaction root = (Transaction) decode(body.getBytes(StandardCharsets.UTF_8)).getMessage();

		Assert.assertEquals(30123, root.getDurationInMicros());
	}

	private void assertFailedOrder(MessageTree tree, String data) {
		Assert.assertEquals("shop", tree.getDomain());
		Assert.assertEquals("node", tree.getHostName());
		Assert.assertEquals("127.0.0.1", tree.getIpAddress());
		Assert.assertEquals("shop-7f000001-482155-7", tree.getMessageId());
		Assert.assertEquals("parent", tree.getParentMessageId());
		Assert.assertEquals("root", tree.getRootMessageId());
		Transaction root = (Transaction) tree.getMessage();

		Assert.assertEquals(TIMESTAMP, root.getTimestamp());
		Assert.assertEquals("URL", root.getType());
		Assert.assertEquals("/orders/{num}", root.getName());
		Assert.assertEquals("ERROR", root.getStatus());
		Assert.assertEquals(30123, root.getDurationInMicros());
		Assert.assertEquals(1, root.getChildren().size());
		Assert.assertEquals(1, tree.getEvents().size());
		Event event = tree.getEvents().get(0);

		Assert.assertEquals("Exception", event.getType());
		Assert.assertEquals("OrderException", event.getName());
		Assert.assertEquals("ERROR", event.getStatus());
		Assert.assertEquals(data, event.getData().toString());
		Assert.assertEquals(data, root.getChildren().get(0).getData().toString());
	}

	private MessageTree decode(byte[] body) {
		ByteBuf frame = Unpooled.buffer(body.length + 4);
		try {
			frame.writeInt(body.length).writeBytes(body);
			frame.readInt(); // TcpSocketReceiver consumes the size before dispatching the frame.
			return CodecHandler.decode(frame);
		} finally {
			frame.release();
		}
	}
}
