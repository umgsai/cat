package com.dianping.cat.message.pipeline.handler;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.message.internal.ByteBufQueue;
import com.dianping.cat.message.pipeline.MessageHandlerAdaptor;
import com.dianping.cat.message.pipeline.MessageHandlerContext;
import com.dianping.cat.status.MessageStatistics;

import io.netty.buffer.ByteBuf;

// Component
public class MessageConveyer extends MessageHandlerAdaptor implements Initializable {
	public static final String ID = "message-conveyer";

	// Inject
	private ByteBufQueue queue;

	// Inject
	private MessageStatistics statistics;

	@Override
	public int getOrder() {
		return 400;
	}

	@Override
	public void handleMessage(MessageHandlerContext ctx, Object msg) {
		if (msg instanceof ByteBuf) {
			ByteBuf buf = (ByteBuf) msg;

			boolean accepted = false;
			try {
				statistics.onBytes(buf.readableBytes());
				accepted = queue.offer(buf);
				if (!accepted) {
					statistics.onOverflowed();
				}
			} finally {
				if (!accepted) {
					buf.release();
				}
			}
		} else {
			ctx.fireMessage(msg);
		}
	}

	@Override
	public void initialize(ComponentContext ctx) {
		queue = ctx.lookup(ByteBufQueue.class);
		statistics = ctx.lookup(MessageStatistics.class);
	}
}
