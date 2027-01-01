package com.dianping.cat.message.internal;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Disposable;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.ConfigureProperty;

import io.netty.buffer.ByteBuf;

import lombok.extern.slf4j.Slf4j;

// Component
@Slf4j
public class DefaultByteBufQueue implements ByteBufQueue, Initializable, Disposable {
	private BlockingQueue<ByteBuf> queue;

	private boolean closed;

	@Override
	public synchronized void dispose() {
		closed = true;
		ByteBuf buf;
		while ((buf = queue.poll()) != null) {
			buf.release();
		}
	}

	@Override
	public synchronized boolean offer(ByteBuf buf) {
		return !closed && queue.offer(buf);
	}

	@Override
	public ByteBuf poll() {
		try {
			return queue.poll(5, TimeUnit.MILLISECONDS);
		} catch (InterruptedException e) {
			log.warn("DefaultByteBufQueue.poll interrupted.", e);
			return null;
		}
	}

	@Override
	public void initialize(ComponentContext ctx) {
		ConfigureManager configureManager = ctx.lookup(ConfigureManager.class);
		int size = configureManager.getIntProperty(ConfigureProperty.SENDER_MESSAGE_QUEUE_SIZE, 5000);

		queue = new ArrayBlockingQueue<ByteBuf>(size);
	}
}
