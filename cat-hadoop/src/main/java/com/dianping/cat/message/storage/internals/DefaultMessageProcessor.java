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

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultMessageProcessor implements MessageProcessor, MessageFinder {
	@Setter
	private BlockDumperManager blockDumperManager;

	@Setter
	private MessageFinderManager finderManager;

	@Setter
	private ServerConfigManager configManager;

	private BlockDumper dumper;

	private int index;

	private BlockingQueue<MessageTree> queue;

	private ConcurrentHashMap<String, Block> blocks = new ConcurrentHashMap<String, Block>();

	private int hour;

	private AtomicBoolean enabled;

	private CountDownLatch latch;

	private int count;

	@Override
	public ByteBuf find(MessageId id) {
		String domain = id.getDomain();
		Block block = blocks.get(domain);

		if (block != null) {
			return block.find(id);
		}

		return null;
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

	private boolean isMonitor() {
		return (++count) % 100000 == 0;
	}

	private MessageTree pollMessage() throws InterruptedException {
		return queue.poll(5, TimeUnit.MILLISECONDS);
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
			log.warn("DefaultMessageProcessor.processMessage failed.", e);
			Cat.logError(e);
		} finally {
			ReferenceCountUtil.release(buffer);
		}
	}

	@Override
	public void run() {
		MessageTree tree;

		try {
			while (enabled.get() || !queue.isEmpty()) {
				tree = pollMessage();

				if (tree != null) {
					if (isMonitor()) {
						Transaction t = Cat.newTransaction("Processor", "index-" + index);

						processMessage(tree);
						t.setStatus(Transaction.SUCCESS);
						t.complete();
					} else {
						processMessage(tree);
					}
				}
			}
		} catch (InterruptedException e) {
			log.warn("DefaultMessageProcessor.run interrupted.", e);
		}


		for (Block block : blocks.values()) {
			try {
				block.finish();

				dumper.dump(block);
			} catch (IOException e) {
				log.warn("finish failed in DefaultMessageProcessor.run.", e);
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
			log.warn("DefaultMessageProcessor.shutdown interrupted.", e);
		}
	}
}
