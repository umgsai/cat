package com.dianping.cat.home.spring.storage;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

import com.dianping.cat.message.storage.Block;
import com.dianping.cat.message.storage.BlockDumper;
import com.dianping.cat.message.storage.BlockWriter;
import com.dianping.cat.message.storage.BucketManager;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.statistic.ServerStatisticManager;
import com.dianping.cat.support.Threads;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringBackedBlockDumper implements BlockDumper {
	@Setter
	private BucketManager bucketManager;

	@Setter
	private ServerConfigManager configManager;

	@Setter
	private ServerStatisticManager statisticManager;

	private final List<BlockingQueue<Block>> queues = new ArrayList<BlockingQueue<Block>>();

	private final List<BlockWriter> writers = new ArrayList<BlockWriter>();

	@Override
	public void awaitTermination() throws InterruptedException {
		int index = 0;

		while (index < 100) {
			boolean allEmpty = true;

			for (BlockingQueue<Block> queue : queues) {
				if (!queue.isEmpty()) {
					allEmpty = false;
					break;
				}
			}

			if (allEmpty) {
				break;
			}
			Thread.sleep(100);
			index++;
		}

		for (BlockWriter writer : writers) {
			writer.shutdown();
		}
	}

	@Override
	public void dump(Block block) throws IOException {
		int hash = Math.abs(block.getDomain().hashCode());
		int index = hash % writers.size();
		BlockingQueue<Block> queue = queues.get(index);
		boolean success = queue.offer(block);

		if (!success) {
			statisticManager.addBlockLoss(1);
			log.warn("Block dump queue is full, index={}.", index);
			Cat.logError(new IllegalStateException("Block dump queue is full, index=" + index));
		} else {
			statisticManager.addBlockTotal(1);
		}
	}

	@Override
	public void initialize(int hour) {
		int threads = configManager.getMessageDumpThreads();

		for (int i = 0; i < threads; i++) {
			BlockingQueue<Block> queue = new ArrayBlockingQueue<Block>(10000);
			BlockWriter writer = newWriter();

			queues.add(queue);
			writers.add(writer);

			writer.initialize(hour, i, queue);
			Threads.forGroup("Cat").start(writer);
		}
	}

	private BlockWriter newWriter() {
		SpringBackedBlockWriter writer = new SpringBackedBlockWriter();

		writer.setBucketManager(bucketManager);
		writer.setStatisticManager(statisticManager);
		return writer;
	}
}
