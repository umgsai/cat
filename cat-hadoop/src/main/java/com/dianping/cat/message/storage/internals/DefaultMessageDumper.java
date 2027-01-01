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
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import com.dianping.cat.message.storage.BlockDumperManager;
import com.dianping.cat.message.storage.BucketManager;
import com.dianping.cat.message.storage.MessageDumper;
import com.dianping.cat.message.storage.MessageProcessor;
import com.dianping.cat.message.storage.MessageProcessorFactory;
import com.dianping.cat.message.storage.exception.MessageQueueFullException;
import com.dianping.cat.support.Threads;

import com.dianping.cat.Cat;
import com.dianping.cat.CatConstants;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultMessageDumper implements MessageDumper {
	@Setter
	private BlockDumperManager blockDumperManager;

	@Setter
	private BucketManager bucketManager;

	@Setter
	private ServerStatisticManager statisticManager;

	@Setter
	private ServerConfigManager configManager;

	@Setter
	private MessageProcessorFactory messageProcessorFactory;

	private List<BlockingQueue<MessageTree>> queues = new ArrayList<BlockingQueue<MessageTree>>();

	private List<MessageProcessor> processors = new ArrayList<MessageProcessor>();

	private AtomicInteger failCount = new AtomicInteger(-1);

	private long total;

	private int processThreads;

	@Override
	public void awaitTermination(int hour) throws InterruptedException {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd HH:mm:ss");
		String date = sdf.format(new Date(hour * TimeHelper.ONE_HOUR));

			log.info("Starting to close message processor, hour={}, startTime={}.", hour, date);
			closeMessageProcessor();
			log.info("Finished closing message processor, hour={}, startTime={}.", hour, date);

			log.info("Starting to close dumper manager, hour={}, startTime={}.", hour, date);
			blockDumperManager.close(hour);
			log.info("Finished closing dumper manager, hour={}, startTime={}.", hour, date);

			log.info("Starting to close bucket manager, hour={}, startTime={}.", hour, date);
			bucketManager.closeBuckets(hour);
			log.info("Finished closing bucket manager, hour={}, startTime={}.", hour, date);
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
			} else {
				TimeUnit.MILLISECONDS.sleep(1);
			}
		}

		for (MessageProcessor processor : processors) {
			processor.shutdown();
		}
	}

	private int getIndex(String key) {
		return (Math.abs(key.hashCode())) % (processThreads);
	}

	public void initialize(int hour) {
		int processThreads = configManager.getMessageProcessorThreads();
		this.processThreads = processThreads;

		for (int i = 0; i < processThreads; i++) {
			BlockingQueue<MessageTree> queue = new ArrayBlockingQueue<MessageTree>(10000);
			MessageProcessor processor = createProcessor(hour, i, queue);

			queues.add(queue);
			processors.add(processor);

			Threads.forGroup("Cat").start(processor);
		}
	}

	@Override
	public void process(MessageTree tree) {
		MessageId id = tree.getFormatMessageId();
		String domain = id.getDomain();
		// hash by ip address and block hash by domain
		// int index = getIndex(id.getDomain());
		int index = getIndex(id.getIpAddressInHex());

		BlockingQueue<MessageTree> queue = queues.get(index);
		boolean success = queue.offer(tree);

		if (!success) {
			statisticManager.addMessageDumpLoss(1);

			if ((failCount.incrementAndGet() % 100) == 0) {
				Cat.logError(new MessageQueueFullException("Error when adding message to queue, fails: " + failCount));

					log.info("Message tree queue is full, failCount={}, index={}.", failCount, index);
				// tree.getBuffer().release();
			}
		} else {
			statisticManager.addMessageSize(domain, tree.getBuffer().readableBytes());

			if ((++total) % CatConstants.SUCCESS_COUNT == 0) {
				statisticManager.addMessageDump(CatConstants.SUCCESS_COUNT);
			}
		}
	}

	private MessageProcessor createProcessor(int hour, int index, BlockingQueue<MessageTree> queue) {
		if (messageProcessorFactory == null) {
			throw new IllegalStateException("MessageProcessorFactory is required.");
		}
		return messageProcessorFactory.createMessageProcessor(hour, index, queue);
	}
}
