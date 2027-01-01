package com.dianping.cat.home.spring.storage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.message.storage.Block;
import com.dianping.cat.message.storage.BlockWriter;
import com.dianping.cat.message.storage.Bucket;
import com.dianping.cat.message.storage.BucketManager;

import com.dianping.cat.Cat;
import com.dianping.cat.configuration.NetworkInterfaceManager;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringBackedBlockWriter implements BlockWriter {
	@Setter
	private BucketManager bucketManager;

	@Setter
	private ServerStatisticManager statisticManager;

	private int index;

	private BlockingQueue<Block> queue;

	private long hour;

	private AtomicBoolean enabled;

	private CountDownLatch latch;

	@Override
	public String getName() {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

		return getClass().getSimpleName() + " " + sdf.format(new Date(TimeUnit.HOURS.toMillis(hour))) + "-" + index;
	}

	@Override
	public void initialize(int hour, int index, BlockingQueue<Block> queue) {
		this.hour = hour;
		this.index = index;
		this.queue = queue;
		enabled = new AtomicBoolean(true);
		latch = new CountDownLatch(1);
	}

	private void processBlock(String ip, Block block) {
		try {
			Bucket bucket = bucketManager.getBucket(block.getDomain(), ip, block.getHour(), true);

			bucket.puts(block.getData(), block.getOffsets());
		} catch (Exception e) {
			log.warn("SpringBackedBlockWriter.processBlock failed.", e);
			Cat.logError(ip, e);
		} catch (Error e) {
			log.warn("SpringBackedBlockWriter.processBlock failed.", e);
			Cat.logError(ip, e);
		} finally {
			block.clear();
		}
	}

	@Override
	public void run() {
		String ip = NetworkInterfaceManager.INSTANCE.getLocalHostAddress();

		try {
			while (enabled.get() || !queue.isEmpty()) {
				Block block = queue.poll(5, TimeUnit.MILLISECONDS);

				if (block != null) {
					long time = System.currentTimeMillis();
					processBlock(ip, block);
					statisticManager.addBlockTime(System.currentTimeMillis() - time);
				}
			}
		} catch (InterruptedException e) {
			log.warn("SpringBackedBlockWriter.run interrupted.", e);
			Thread.currentThread().interrupt();
		}
		latch.countDown();
	}

	@Override
	public void shutdown() {
		enabled.set(false);

		try {
			latch.await();
		} catch (InterruptedException e) {
			log.warn("SpringBackedBlockWriter.shutdown interrupted.", e);
			Thread.currentThread().interrupt();
		}

		while (true) {
			Block block = queue.poll();

			if (block == null) {
				break;
			}
			processBlock(NetworkInterfaceManager.INSTANCE.getLocalHostAddress(), block);
		}
	}
}
