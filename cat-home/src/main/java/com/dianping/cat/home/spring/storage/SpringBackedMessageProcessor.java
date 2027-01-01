package com.dianping.cat.home.spring.storage;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import io.netty.buffer.ByteBuf;
import io.netty.util.ReferenceCountUtil;
import com.dianping.cat.message.storage.Block;
import com.dianping.cat.message.storage.BlockDumper;
import com.dianping.cat.message.storage.BlockDumperManager;
import com.dianping.cat.message.storage.MessageFinder;
import com.dianping.cat.message.storage.MessageFinderManager;
import com.dianping.cat.message.storage.MessageProcessor;
import com.dianping.cat.message.storage.internals.DefaultBlock;

import com.dianping.cat.Cat;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringBackedMessageProcessor implements MessageProcessor, MessageFinder {
	@Setter
	private BlockDumperManager blockDumperManager;

	@Setter
	private MessageFinderManager finderManager;

	private BlockDumper dumper;

	private int index;

	private BlockingQueue<MessageTree> queue;

	private final ConcurrentHashMap<String, Block> blocks = new ConcurrentHashMap<String, Block>();

	private int hour;

	private AtomicBoolean enabled;

	private CountDownLatch latch;

	@Override
	public ByteBuf find(MessageId id) {
		Block block = blocks.get(id.getDomain());

		return block == null ? null : block.find(id);
	}

	@Override
	public String getName() {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

		return getClass().getSimpleName() + " " + sdf.format(new Date(TimeUnit.HOURS.toMillis(hour))) + "-" + index;
	}

	@Override
	public void initialize(int hour, int index, BlockingQueue<MessageTree> queue) {
		this.index = index;
		this.queue = queue;
		enabled = new AtomicBoolean(true);
		dumper = blockDumperManager.findOrCreate(hour);
		this.hour = hour;
		latch = new CountDownLatch(1);
		finderManager.register(hour, this);
	}

	private void processMessage(MessageTree tree) {
		MessageId id = tree.getFormatMessageId();
		String domain = id.getDomain();
		int hour = id.getHour();
		Block block = blocks.get(domain);

		if (block == null) {
			block = new DefaultBlock(domain, hour);
			blocks.put(domain, block);
		}

		ByteBuf buffer = tree.getBuffer();

		try {
			if (block.isFull()) {
				block.finish();
				dumper.dump(block);

				block = new DefaultBlock(domain, hour);
				blocks.put(domain, block);
			}
			block.pack(id, buffer);
		} catch (Exception e) {
			log.warn("SpringBackedMessageProcessor.processMessage failed.", e);
			Cat.logError(e);
		} finally {
			ReferenceCountUtil.release(buffer);
		}
	}

	private MessageTree pollMessage() throws InterruptedException {
		return queue.poll(5, TimeUnit.MILLISECONDS);
	}

	@Override
	public void run() {
		try {
			while (enabled.get() || !queue.isEmpty()) {
				MessageTree tree = pollMessage();

				if (tree != null) {
					processMessage(tree);
				}
			}
		} catch (InterruptedException e) {
			log.warn("SpringBackedMessageProcessor.run interrupted.", e);
			Thread.currentThread().interrupt();
		}

		for (Block block : blocks.values()) {
			try {
				block.finish();
				dumper.dump(block);
			} catch (IOException e) {
				log.warn("finish failed in SpringBackedMessageProcessor.run.", e);
				Cat.logError(e);
			}
		}
		blocks.clear();
		latch.countDown();
	}

	@Override
	public void shutdown() {
		enabled.set(false);

		try {
			latch.await();
		} catch (InterruptedException e) {
			log.warn("SpringBackedMessageProcessor.shutdown interrupted.", e);
			Thread.currentThread().interrupt();
		}
	}
}
