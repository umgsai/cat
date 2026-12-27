package com.dianping.cat.message.pipeline;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.CatClientTestSupport;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.ConfigureProperty;
import com.dianping.cat.configuration.DefaultConfigureManager;
import com.dianping.cat.message.internal.ByteBufQueue;
import com.dianping.cat.message.internal.DefaultEvent;
import com.dianping.cat.message.internal.DefaultMessageTree;
import com.dianping.cat.message.pipeline.handler.MessageConveyer;
import com.dianping.cat.message.pipeline.handler.MessageSerializer;
import com.dianping.cat.status.MessageStatistics;
import com.dianping.cat.status.StatusInfoCollector;
import com.dianping.cat.status.model.StatusInfoHelper;
import com.dianping.cat.status.model.entity.Extension;
import com.dianping.cat.status.model.entity.StatusInfo;
import com.dianping.cat.status.model.entity.ThreadsInfo;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;

public class MessagePipelineTest extends CatClientTestSupport {
	private static final int PRODUCERS = 8;
	private static final int FRAMES_PER_PRODUCER = 2048;
	private static final int FRAME_COUNT = PRODUCERS * FRAMES_PER_PRODUCER;

	private int m_count;

	private ByteBufQueue configureQueue(int capacity) {
		componentContext().registerComponent(ConfigureManager.class, new DefaultConfigureManager() {
			@Override
			public int getIntProperty(String name, int defaultValue) {
				return ConfigureProperty.SENDER_MESSAGE_QUEUE_SIZE.equals(name) ? capacity
				      : super.getIntProperty(name, defaultValue);
			}
		});
		return componentContext().lookup(ByteBufQueue.class);
	}

	@Test
	public void conveyerReleasesOnlyRejectedFrames() {
		ByteBufQueue queue = configureQueue(1);
		MessageConveyer conveyer = new MessageConveyer();
		conveyer.initialize(componentContext());
		ByteBuf first = Unpooled.buffer(1).writeByte(1);
		ByteBuf second = Unpooled.buffer(1).writeByte(2);

		try {
			conveyer.handleMessage(null, first);
			conveyer.handleMessage(null, second);
			Assert.assertSame(first, queue.poll());
			Assert.assertEquals(1, first.refCnt());
			Assert.assertEquals(1, componentContext().lookup(MessageStatistics.class).getOverflowed());
			Assert.assertEquals(0, second.refCnt());
		} finally {
			first.release();
			if (second.refCnt() > 0) {
				second.release();
			}
		}
	}

	@Test
	public void countsAllConcurrentFramesWhenQueueHasRoom() throws Exception {
		assertConcurrentDelivery(FRAME_COUNT);
	}

	@Test
	public void countsRejectedConcurrentFramesWhenQueueFills() throws Exception {
		assertConcurrentDelivery(64);
	}

	private void assertConcurrentDelivery(int capacity) throws Exception {
		ByteBufQueue queue = configureQueue(capacity);
		MessageConveyer conveyer = new MessageConveyer();
		conveyer.initialize(componentContext());
		ByteBuf[] frames = new ByteBuf[FRAME_COUNT];
		long expectedBytes = 0;
		for (int i = 0; i < frames.length; i++) {
			int length = 1 + i % 16;
			frames[i] = Unpooled.buffer(16).writeZero(length);
			expectedBytes += length;
		}

		sendConcurrently(conveyer, frames);

		// Drain only after all producers finish so the capacity fixes the number accepted.
		int accepted = 0;
		ByteBuf queued;
		while ((queued = queue.poll()) != null) {
			Assert.assertTrue(queued.release());
			accepted++;
		}
		Assert.assertEquals(capacity, accepted);
		for (ByteBuf frame : frames) {
			Assert.assertEquals(0, frame.refCnt());
		}

		MessageStatistics statistics = componentContext().lookup(MessageStatistics.class);
		Assert.assertEquals(frames.length, statistics.getProduced());
		Assert.assertEquals(frames.length - accepted, statistics.getOverflowed());
		Assert.assertEquals(expectedBytes, statistics.getBytes());

		StatusInfo status = new StatusInfo();
		status.accept(new StatusInfoCollector(statistics, "") {
			@Override
			public void visitThread(ThreadsInfo thread) {
				// Skip the thread dump and JVM-wide contention monitoring in this test.
			}
		});
		Extension usage = StatusInfoHelper.fromXml(status.toString()).findExtension("CatUsage");
		Assert.assertEquals(frames.length, usage.findExtensionDetail("Produced").getValue(), 0);
		Assert.assertEquals(frames.length - accepted, usage.findExtensionDetail("Overflowed").getValue(), 0);
		Assert.assertEquals(expectedBytes, usage.findExtensionDetail("Bytes").getValue(), 0);
	}

	private void sendConcurrently(MessageConveyer conveyer, ByteBuf[] frames) throws Exception {
		CyclicBarrier start = new CyclicBarrier(PRODUCERS);
		try (ExecutorService pool = Executors.newFixedThreadPool(PRODUCERS)) {
			List<Future<Void>> tasks = new ArrayList<>();
			for (int producer = 0; producer < PRODUCERS; producer++) {
				int first = producer * FRAMES_PER_PRODUCER;
				tasks.add(pool.submit(() -> {
					start.await(5, TimeUnit.SECONDS);
					for (int i = first; i < first + FRAMES_PER_PRODUCER; i++) {
						conveyer.handleMessage(null, frames[i]);
					}
					return null;
				}));
			}
			for (Future<Void> task : tasks) {
				task.get();
			}
		}
	}

	@Test
	public void serializerFramesNativeEventWithUtf8ByteLength() {
		DefaultMessageTree tree = new DefaultMessageTree(null);
		DefaultEvent event = new DefaultEvent("Cache", "lookup");
		event.setTimestamp(1735758245006L);
		event.setStatus("0");
		event.addData("命中");
		tree.setDomain("shop");
		tree.setHostName("node");
		tree.setIpAddress("127.0.0.1");
		tree.setMessageId("shop-7f000001-482155-7");
		tree.setMessage(event);

		DefaultMessagePipeline pipeline = new DefaultMessagePipeline();
		pipeline.addLast(new MessageSerializer());
		pipeline.addLast(new MessageHandlerAdaptor() {
			@Override
			public void handleMessage(MessageHandlerContext ctx, Object message) {
				ByteBuf frame = (ByteBuf) message;
				try {
					int length = frame.readInt();
					Assert.assertEquals(frame.readableBytes(), length);
					Assert.assertEquals("4e54310473686f70046e6f6465093132372e302e302e31000000"
					      + "1673686f702d37663030303030312d3438323135352d37000000"
					      + "458ed9839ac232054361636865066c6f6f6b7570013006e591bde4b8ad", ByteBufUtil.hexDump(frame));
					m_count++;
				} finally {
					frame.release();
				}
			}
		});
		pipeline.headContext(tree).fireMessage(tree);
		Assert.assertEquals(1, m_count);
	}

	@Test
	public void test() {
		componentContext().registerComponent(MessageHandler.class, new CounterHandler());

		MessagePipeline pipeline = componentContext().lookup(MessagePipeline.class);
		DefaultMessageTree tree = new DefaultMessageTree(null);
		MessageHandlerContext ctx = pipeline.headContext(tree);

		ctx.fireMessage(tree);
		ctx.fireMessage(tree);

		Assert.assertEquals(2, m_count);
	}

	private class CounterHandler implements MessageHandler {
		@Override
		public int getOrder() {
			return 0;
		}

		@Override
		public void handleMessage(MessageHandlerContext ctx, Object msg) {
			m_count++;
		}
	}
}
