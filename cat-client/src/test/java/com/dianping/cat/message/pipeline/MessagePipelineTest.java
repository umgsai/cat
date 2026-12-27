package com.dianping.cat.message.pipeline;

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

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufUtil;
import io.netty.buffer.Unpooled;

public class MessagePipelineTest extends CatClientTestSupport {
	private int m_count;

	@Test
	public void conveyerReleasesOnlyRejectedFrames() {
		componentContext().registerComponent(ConfigureManager.class, new DefaultConfigureManager() {
			@Override
			public int getIntProperty(String name, int defaultValue) {
				return ConfigureProperty.SENDER_MESSAGE_QUEUE_SIZE.equals(name) ? 1 : super.getIntProperty(name, defaultValue);
			}
		});
		ByteBufQueue queue = componentContext().lookup(ByteBufQueue.class);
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
