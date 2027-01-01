package com.dianping.cat.network;

import java.util.Iterator;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.component.lifecycle.LogEnabled;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.message.internal.ByteBufQueue;
import com.dianping.cat.support.Threads.Task;

import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;
import io.netty.channel.ChannelFutureListener;
import io.netty.channel.ChannelHandler.Sharable;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;

import lombok.extern.slf4j.Slf4j;

// Component
@Slf4j
@Sharable
public class MessageTransporter extends ChannelInboundHandlerAdapter implements Initializable, LogEnabled, Task {
	// Inject
	private ByteBufQueue queue;

	private List<Channel> channels = new CopyOnWriteArrayList<>();

	private AtomicBoolean enabled = new AtomicBoolean(true);

	private CountDownLatch latch = new CountDownLatch(1);

	private final AtomicLong failedWrites = new AtomicLong();

	private final ChannelFutureListener writeListener = future -> {
		if (!future.isSuccess()) {
			recordWriteFailure(future.cause());
		}
	};

	private Logger logger;

	@Override
	public void channelActive(ChannelHandlerContext ctx) throws Exception {
		Channel channel = ctx.channel();

		channels.add(channel);
		logger.info("Connected to CAT server %s, %s", channel.remoteAddress(), channel);

		super.channelActive(ctx);
	}

	@Override
	public void channelInactive(ChannelHandlerContext ctx) throws Exception {
		Channel channel = ctx.channel();

		channels.remove(channel);
		logger.info("Disconnected from CAT server %s, %s", channel.remoteAddress(), channel);

		super.channelInactive(ctx);
	}

	@Override
	public void enableLogging(Logger logger) {
		this.logger = logger;
	}

	public List<Channel> getActiveChannels() {
		return channels;
	}

	long getFailedWriteCount() {
		return failedWrites.get();
	}

	@Override
	public String getName() {
		return getClass().getSimpleName();
	}

	@Override
	public void initialize(ComponentContext ctx) {
		queue = ctx.lookup(ByteBufQueue.class);
	}

	@Override
	public void run() {
		ByteBuf pending = null;
		try {
			while (true) {
				boolean draining = !enabled.get();
				if (pending == null) {
					pending = queue.poll();
				}
				if (pending != null && write(pending)) {
					// Only keep a frame pending while waiting for a writable channel.
					pending = null;
				} else if (draining) {
					break;
				} else {
					TimeUnit.MILLISECONDS.sleep(5);
				}
			}
		} catch (InterruptedException e) {
			log.warn("MessageTransporter.run interrupted.", e);
			Thread.currentThread().interrupt();
		} finally {
			if (pending != null) {
				pending.release();
			}
			latch.countDown();
		}
	}

	@Override
	public void shutdown() {
		enabled.set(false);

		try {
			latch.await();
		} catch (InterruptedException e) {
			log.warn("MessageTransporter.shutdown interrupted.", e);
		}
	}

	private void recordWriteFailure(Throwable cause) {
		long count = failedWrites.incrementAndGet();
		if (Long.bitCount(count) == 1) {
			logger.warn(cause, "Failed to write a CAT message, total failed writes: %d", count);
		}
	}

	private boolean write(ByteBuf frame) {
		Iterator<Channel> channels = this.channels.iterator();
		if (!channels.hasNext()) {
			return false;
		}
		Channel channel = channels.next();
		if (!channel.isActive() || !channel.isWritable()) {
			return false;
		}

		ChannelFuture write;
		try {
			write = channel.writeAndFlush(frame);
		} catch (RuntimeException e) {
			log.warn("MessageTransporter.write failed.", e);
			// The write was rejected before the channel took ownership.
			frame.release();
			recordWriteFailure(e);
			return true;
		}
		// Netty releases accepted frames even when the write fails later.
		write.addListener(writeListener);
		return true;
	}
}
