package com.dianping.cat.network;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.dianping.cat.CatClientTestSupport;
import com.dianping.cat.message.pipeline.handler.MessageConveyer;
import com.dianping.cat.status.MessageStatistics;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelPromise;
import io.netty.channel.embedded.EmbeddedChannel;

public class MessageTransporterTest extends CatClientTestSupport {
	private final MessageConveyer conveyer = new MessageConveyer();
	private MessageTransporter transporter;
	private Thread worker;

	@Before
	public void startWorker() {
		transporter = componentContext().lookup(MessageTransporter.class);
		conveyer.initialize(componentContext());
		worker = new Thread(transporter::run);
		worker.start();
	}

	@After
	public void stopWorker() throws InterruptedException {
		transporter.shutdown();
		worker.join(2000);
		Assert.assertFalse(worker.isAlive());
	}

	@Test(timeout = 5000)
	public void releasesRejectedFrameAndKeepsSendingAfterSynchronousException() throws Exception {
		CompletableFuture<Object> rejected = new CompletableFuture<>();
		EmbeddedChannel channel = new EmbeddedChannel(transporter) {
			@Override
			public ChannelFuture writeAndFlush(Object message) {
				rejected.complete(message);
				throw new IllegalStateException("Rejected before handoff");
			}
		};
		ByteBuf frame = send("orders-7f000001-499538-1");
		try {
			Assert.assertSame(frame, rejected.get(2, TimeUnit.SECONDS));
		} finally {
			channel.finishAndReleaseAll();
		}
		assertNextFrameDeliveredOnce();
		Assert.assertEquals(1, transporter.getFailedWriteCount());
		Assert.assertEquals(0, frame.refCnt());
	}

	@Test(timeout = 5000)
	public void leavesReleaseToNettyWhenAnAcceptedWriteFailsLater() throws Exception {
		CompletableFuture<ChannelPromise> accepted = new CompletableFuture<>();
		EmbeddedChannel channel = new EmbeddedChannel(transporter) {
			@Override
			public ChannelFuture writeAndFlush(Object message) {
				ChannelPromise promise = newPromise();
				accepted.complete(promise);
				return promise;
			}
		};
		ByteBuf frame = send("orders-7f000001-499538-2");
		ChannelPromise write;
		try {
			write = accepted.get(2, TimeUnit.SECONDS);
		} finally {
			channel.finishAndReleaseAll();
		}
		// Complete the old write only after the replacement channel has delivered its frame.
		assertNextFrameDeliveredOnce();
		Assert.assertEquals(0, transporter.getFailedWriteCount());
		Assert.assertEquals(1, frame.refCnt());
		frame.retain(); // A spare reference makes a double release observable.
		try {
			frame.release(); // Simulate Netty releasing the failed write.
			write.setFailure(new IOException("Connection lost"));
			Assert.assertEquals(1, transporter.getFailedWriteCount());
			Assert.assertEquals(1, frame.refCnt());
		} finally {
			frame.release();
		}
		Assert.assertEquals(0, frame.refCnt());
	}

	private void assertNextFrameDeliveredOnce() throws Exception {
		CompletableFuture<ChannelFuture> sent = new CompletableFuture<>();
		EmbeddedChannel recovered = new EmbeddedChannel(transporter) {
			@Override
			public ChannelFuture writeAndFlush(Object message) {
				ChannelFuture write = super.writeAndFlush(message);
				sent.complete(write);
				return write;
			}
		};
		try {
			String id = "orders-7f000001-499538-3";
			ByteBuf frame = send(id);
			sent.get(2, TimeUnit.SECONDS).sync();
			Assert.assertTrue(worker.isAlive());
			transporter.shutdown();
			Assert.assertSame(frame, recovered.readOutbound());
			try {
				Assert.assertEquals(1, frame.refCnt());
				Assert.assertEquals(id, frame.toString(StandardCharsets.UTF_8));
			} finally {
				frame.release();
			}
			Assert.assertEquals(0, frame.refCnt());
			Assert.assertNull(recovered.readOutbound());
			MessageStatistics statistics = componentContext().lookup(MessageStatistics.class);
			Assert.assertEquals(2, statistics.getProduced());
			Assert.assertEquals(0, statistics.getOverflowed());
		} finally {
			recovered.finishAndReleaseAll();
		}
	}

	private ByteBuf send(String id) {
		ByteBuf frame = Unpooled.copiedBuffer(id, StandardCharsets.UTF_8);
		conveyer.handleMessage(null, frame);
		return frame;
	}
}
