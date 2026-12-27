package com.dianping.cat.network;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.component.lifecycle.LogEnabled;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.message.internal.ByteBufQueue;
import com.dianping.cat.support.Threads.Task;

import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

// Component
@Sharable
public class MessageTransporter extends ChannelInboundHandlerAdapter implements Initializable, LogEnabled, Task {
	// Inject
	private ByteBufQueue m_queue;

	private List<Channel> m_channels = new CopyOnWriteArrayList<>();

	private AtomicBoolean m_enabled = new AtomicBoolean(true);

	private CountDownLatch m_latch = new CountDownLatch(1);

	private Logger m_logger;

	@Override
	public void channelActive(ChannelHandlerContext ctx) throws Exception {
		Channel channel = ctx.channel();

		m_channels.add(channel);
		m_logger.info("Connected to CAT server %s, %s", channel.remoteAddress(), channel);

		super.channelActive(ctx);
	}

	@Override
	public void channelInactive(ChannelHandlerContext ctx) throws Exception {
		Channel channel = ctx.channel();

		m_channels.remove(channel);
		m_logger.info("Disconnected from CAT server %s, %s", channel.remoteAddress(), channel);

		super.channelInactive(ctx);
	}

	@Override
	public void enableLogging(Logger logger) {
		m_logger = logger;
	}

	public List<Channel> getActiveChannels() {
		return m_channels;
	}

	@Override
	public String getName() {
		return getClass().getSimpleName();
	}

	@Override
	public void initialize(ComponentContext ctx) {
		m_queue = ctx.lookup(ByteBufQueue.class);
	}

	@Override
	public void run() {
		ByteBuf pending = null;
		try {
			while (true) {
				boolean draining = !m_enabled.get();
				if (pending == null) {
					pending = m_queue.poll();
				}
				if (pending != null && write(pending)) {
					// Netty owns this frame, including during the final drain.
					pending = null;
				} else if (draining) {
					break;
				} else {
					TimeUnit.MILLISECONDS.sleep(5);
				}
			}
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} finally {
			if (pending != null) {
				pending.release();
			}
			m_latch.countDown();
		}
	}

	@Override
	public void shutdown() {
		m_enabled.set(false);

		try {
			m_latch.await();
		} catch (InterruptedException e) {
			// ignore it
		}
	}

	private boolean write(ByteBuf tree) {
		Iterator<Channel> channels = m_channels.iterator();
		if (channels.hasNext()) {
			Channel channel = channels.next();
			if (channel.isActive() && channel.isWritable()) {
				channel.writeAndFlush(tree);
				return true;
			}
		}

		return false;
	}
}
