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
package com.dianping.cat.consumer.dump;

import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;

import com.dianping.cat.support.Threads.Task;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.storage.LocalMessageBucket;
import com.dianping.cat.message.storage.MessageBlock;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class BlockDumper implements Task {
	private final AtomicLong errors = new AtomicLong();

	private ConcurrentHashMap<String, LocalMessageBucket> buckets;

	private BlockingQueue<MessageBlock> messageBlocks;

	private ServerStatisticManager serverStateManager;

	private ThreadPoolExecutor executors;

	public BlockDumper(ConcurrentHashMap<String, LocalMessageBucket> buckets, BlockingQueue<MessageBlock> messageBlock,
							ServerStatisticManager stateManager, ServerConfigManager configManager) {
		int thread = configManager.getBlockDumpThread();

		this.buckets = buckets;
		messageBlocks = messageBlock;
		serverStateManager = stateManager;
		executors = new ThreadPoolExecutor(thread, thread, 10, TimeUnit.SECONDS,	new ArrayBlockingQueue<Runnable>(5000),
								new ThreadPoolExecutor.CallerRunsPolicy());
	}

	@Override
	public String getName() {
		return "LocalMessageBucketManager-BlockDumper";
	}

	@Override
	public void run() {
		try {
			while (true) {
				MessageBlock block = messageBlocks.poll(5, TimeUnit.MILLISECONDS);

				if (block != null) {
					executors.submit(new FlushBlockTask(block));
				}
			}
		} catch (InterruptedException e) {
			log.warn("BlockDumper.run interrupted.", e);
		}
	}

	private void flushBlock(MessageBlock block) {
		long time = System.currentTimeMillis();
		String dataFile = block.getDataFile();
		LocalMessageBucket bucket = buckets.get(dataFile);

		try {
			bucket.getWriter().writeBlock(block);
		} catch (Throwable e) {
			long count = errors.incrementAndGet();

			if (count == 1 || count % 100 == 0) {
				log.warn("Failed to dump block, dataFile={}, errors={}.", dataFile, count, e);
				Cat.logError(new RuntimeException("Error when dumping for bucket: " + dataFile + ".", e));
			}
		}
		serverStateManager.addBlockTotal(1);
		long duration = System.currentTimeMillis() - time;
		serverStateManager.addBlockTime(duration);
	}

	@Override
	public void shutdown() {
	}

	public class FlushBlockTask implements Task {

		private MessageBlock block;

		public FlushBlockTask(MessageBlock block) {
			this.block = block;
		}

		@Override
		public void run() {
			flushBlock(block);
		}

		@Override
		public String getName() {
			return "flush-block";
		}

		@Override
		public void shutdown() {
		}

	}
}
