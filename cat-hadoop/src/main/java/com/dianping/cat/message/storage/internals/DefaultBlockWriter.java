/*
 * Copyright (c) 2011-2018, Meituan Dianping. All Rights Reserved.
 *
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dianping.cat.message.storage.internals;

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
import com.dianping.cat.message.Transaction;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultBlockWriter implements BlockWriter {

	@Setter
	private BucketManager bucketManager;

	@Setter
	private ServerStatisticManager statisticManager;

	private int index;

	private BlockingQueue<Block> queue;

	private long hour;

	private int count;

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
			boolean monitor = (++count) % 1000 == 0;

			if (monitor) {
				Transaction t = Cat.newTransaction("Block", block.getDomain());

				try {
					bucket.puts(block.getData(), block.getOffsets());
				} catch (Exception e) {
					log.warn("DefaultBlockWriter.processBlock failed.", e);
					Cat.logError(ip, e);
					t.setStatus(Transaction.SUCCESS);
				}

				t.setStatus(Transaction.SUCCESS);
				t.complete();
			} else {
				try {
					bucket.puts(block.getData(), block.getOffsets());
				} catch (Exception e) {
					log.warn("DefaultBlockWriter.processBlock failed.", e);
					Cat.logError(ip, e);
				}
			}
		} catch (Exception e) {
			log.warn("DefaultBlockWriter.processBlock failed.", e);
			Cat.logError(ip, e);
		} catch (Error e) {
			log.warn("DefaultBlockWriter.processBlock failed.", e);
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
					long duration = System.currentTimeMillis() - time;

					statisticManager.addBlockTime(duration);
				}
			}
		} catch (InterruptedException e) {
			log.warn("DefaultBlockWriter.run interrupted.", e);
		}

		latch.countDown();
	}

	@Override
	public void shutdown() {
		enabled.set(false);

		try {
			latch.await();
		} catch (InterruptedException e) {
			log.warn("DefaultBlockWriter.shutdown interrupted.", e);
		}
		while (true) {
			Block block = queue.poll();

			if (block != null) {
				processBlock(NetworkInterfaceManager.INSTANCE.getLocalHostAddress(), block);
			} else {
				break;
			}
		}
	}

}
