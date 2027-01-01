package com.dianping.cat.home.spring.storage;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import com.dianping.cat.message.storage.BlockDumperManager;
import com.dianping.cat.message.storage.BucketManager;
import com.dianping.cat.message.storage.MessageDumper;
import com.dianping.cat.message.storage.MessageFinderManager;
import com.dianping.cat.message.storage.MessageProcessor;

import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.spi.BufReleaseHelper;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;
import com.dianping.cat.statistic.ServerStatisticManager;
import com.dianping.cat.support.Threads;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringBackedMessageDumper implements MessageDumper {
	@Setter
	private BlockDumperManager blockDumperManager;

	@Setter
	private BucketManager bucketManager;

	@Setter
	private ServerConfigManager configManager;

	@Setter
	private MessageFinderManager finderManager;

	@Setter
	private ServerStatisticManager statisticManager;

	private final List<BlockingQueue<MessageTree>> queues = new ArrayList<BlockingQueue<MessageTree>>();

	private final List<MessageProcessor> processors = new ArrayList<MessageProcessor>();

	private int processThreads;

	@Override
	public void awaitTermination(int hour) throws InterruptedException {
		closeMessageProcessor();
		blockDumperManager.close(hour);
		bucketManager.closeBuckets(hour);
	}

	private void closeMessageProcessor() throws InterruptedException {
		while (true) {
			boolean allEmpty = true;

			for (BlockingQueue<MessageTree> queue : queues) {
				if (!queue.isEmpty()) {
					allEmpty = false;
					break;
				}
			}

			if (allEmpty) {
				break;
			}
			Thread.sleep(1);
		}

		for (MessageProcessor processor : processors) {
			processor.shutdown();
		}
	}

	@Override
	public void initialize(int hour) {
		processThreads = configManager.getMessageProcessorThreads();

		for (int i = 0; i < processThreads; i++) {
			BlockingQueue<MessageTree> queue = new ArrayBlockingQueue<MessageTree>(10000);
			MessageProcessor processor = newProcessor();

			queues.add(queue);
			processors.add(processor);

			processor.initialize(hour, i, queue);
			Threads.forGroup("Cat").start(processor);
		}
	}

	private int getIndex(String key) {
		return Math.abs(key.hashCode()) % processThreads;
	}

	private MessageProcessor newProcessor() {
		SpringBackedMessageProcessor processor = new SpringBackedMessageProcessor();

		processor.setBlockDumperManager(blockDumperManager);
		processor.setFinderManager(finderManager);
		return processor;
	}

	@Override
	public void process(MessageTree tree) {
		MessageId id = tree.getFormatMessageId();
		String domain = id.getDomain();
		int index = getIndex(id.getIpAddressInHex());
		int size = tree.getBuffer().readableBytes();
		BlockingQueue<MessageTree> queue = queues.get(index);
		boolean success = queue.offer(tree);

		if (!success) {
			statisticManager.addMessageDumpLoss(1);
			log.warn("Message tree queue is full, index={}.", index);
			BufReleaseHelper.release(tree.getBuffer());
		} else {
			statisticManager.addMessageSize(domain, size);
		}
	}
}
