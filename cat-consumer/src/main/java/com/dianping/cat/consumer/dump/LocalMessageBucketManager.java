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

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.LockSupport;
import java.util.stream.Stream;

import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import com.dianping.cat.Cat;
import com.dianping.cat.CatConstants;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.configuration.NetworkInterfaceManager;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.PathBuilder;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.DefaultMessageTree;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.storage.LocalMessageBucket;
import com.dianping.cat.message.storage.MessageBlock;
import com.dianping.cat.message.storage.MessageBucketFactory;
import com.dianping.cat.message.storage.MessageBucketManager;
import com.dianping.cat.message.tree.MessageId;
import com.dianping.cat.statistic.ServerStatisticManager;

import io.netty.buffer.ByteBuf;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalMessageBucketManager implements MessageBucketManager {
	public static final String ID = "local";

	@Setter
	private ServerConfigManager configManager;

	@Setter
	private ServerStatisticManager serverStateManager;

	@Setter
	private PathBuilder pathBuilder;

	@Setter
	private MessageBucketFactory bucketFactory;

	private ConcurrentHashMap<String, LocalMessageBucket> buckets = new ConcurrentHashMap<String, LocalMessageBucket>();

	private Set<LocalMessageBucket> factoryBuckets = Collections.synchronizedSet(
	      Collections.newSetFromMap(new IdentityHashMap<LocalMessageBucket, Boolean>()));

	@Setter
	private File baseDir;

	@Setter
	private String localIp = NetworkInterfaceManager.INSTANCE.getLocalHostAddress();

	private long total;

	private int gzipThreads = 20;

	private int gzipMessageSize = 5000;

	private int messageBlockSize = 5000;

	private BlockingQueue<MessageBlock> messageBlocks = new LinkedBlockingQueue<MessageBlock>(messageBlockSize);

	private List<BlockingQueue<MessageItem>> messageQueues = new ArrayList<BlockingQueue<MessageItem>>();

	private BlockingQueue<MessageItem> fallbackQueue;

	@Override
	public void archive(long startTime) {
		ensureInitialized();

		String path = pathBuilder.getLogviewPath(new Date(startTime), "");
		List<String> keys = new ArrayList<String>();

		for (String key : buckets.keySet()) {
			if (key.startsWith(path)) {
				keys.add(key);
			}
		}
		for (String key : keys) {
			try {
				LocalMessageBucket bucket = buckets.get(key);
				MessageBlock block = bucket.flushBlock();

				if (block != null) {
					messageBlocks.put(block);
				}
			} catch (Exception e) {
				log.warn("LocalMessageBucketManager.archive failed.", e);
				Cat.logError(e);
			}
		}
	}

	public List<String> findCloseBuckets() {
		ensureInitialized();

		final Set<String> paths = new HashSet<String>();

		for (String path : listRelativeFiles(baseDir)) {
			if (shouldUpload(path)) {
				int index = path.indexOf(".idx");

				if (index == -1) {
					paths.add(path);
				} else {
					paths.add(path.substring(0, index));
				}
			}
		}
		return new ArrayList<String>(paths);
	}

	private void ensureInitialized() {
		if (!initialized) {
			initialize();
		}
	}

	private volatile boolean initialized;

	public synchronized void initialize() {
		if (initialized) {
			return;
		}
		if (configManager == null) {
			throw new IllegalStateException("ServerConfigManager is required for local message bucket manager.");
		}
		if (serverStateManager == null) {
			throw new IllegalStateException("ServerStatisticManager is required for local message bucket manager.");
		}
		if (pathBuilder == null) {
			throw new IllegalStateException("PathBuilder is required for local message bucket manager.");
		}
		if (bucketFactory == null) {
			throw new IllegalStateException("MessageBucketFactory is required for local message bucket manager.");
		}

		if (!configManager.isUseNewStorage()) {
			baseDir = new File(configManager.getHdfsLocalBaseDir(ServerConfigManager.DUMP_DIR));

			Threads.forGroup("cat").start(new BlockDumper(buckets, messageBlocks, serverStateManager, configManager));
			Threads.forGroup("cat").start(new CloseBucketChecker());

			if (configManager.isLocalMode()) {
				gzipThreads = 2;
			}

			for (int i = 0; i < gzipThreads; i++) {
				LinkedBlockingQueue<MessageItem> messageQueue = new LinkedBlockingQueue<MessageItem>(gzipMessageSize);

				messageQueues.add(messageQueue);
				Threads.forGroup("cat").start(new MessageGzip(messageQueue, i));
			}
			fallbackQueue = messageQueues.get(gzipThreads - 1);
		}
		initialized = true;
	}

	@Override
	public MessageTree loadMessage(String messageId) {
		ensureInitialized();

		Transaction t = Cat.newTransaction("BucketService", getClass().getSimpleName());

		t.setStatus(Message.SUCCESS);

		try {
			MessageId id = MessageId.parse(messageId);
			final String path = pathBuilder.getLogviewPath(new Date(id.getTimestamp()), "");
			final File dir = new File(baseDir, path);
			final String key = id.getDomain() + '-' + id.getIpAddress();
			final List<String> paths = new ArrayList<String>();

			for (String name : listRelativeFiles(dir)) {
				if (name.contains(key) && !name.endsWith(".idx")) {
					paths.add(path + name);
				}
			}

			for (String dataFile : paths) {
				LocalMessageBucket bucket = buckets.get(dataFile);

				if (bucket != null) {
					MessageBlock block = bucket.flushBlock();

					if (block != null) {
						boolean first = messageBlocks.offer(block);

						LockSupport.parkNanos(200 * 1000 * 1000L); // wait 200 ms

						if (!first) {
							boolean retry = messageBlocks.offer(block);

							if (!retry) {
								Cat.logError(new RuntimeException("error flush block when read logview"));
							} else {
								LockSupport.parkNanos(200 * 1000 * 1000L); // wait 200 ms
							}
						}
					}
					MessageTree tree = bucket.findById(messageId);

					if (tree != null && tree.getMessageId().equals(messageId)) {
						t.addData("path", dataFile);
						return tree;
					}
				} else {
					File file = new File(baseDir, dataFile);

					if (file.exists()) {
						try {
							bucket = createBucket(dataFile);

							MessageTree tree = bucket.findById(messageId);

							if (tree != null && tree.getMessageId().equals(messageId)) {
								t.addData("path", dataFile);
								return tree;
							}
						} catch (Exception e) {
							log.warn("LocalMessageBucketManager.loadMessage failed.", e);
							Cat.logError(e);
						} finally {
							if (bucket != null) {
								bucket.close();
								releaseBucket(bucket);
							}
						}
					}
				}
			}
			return null;
		} catch (Throwable e) {
			log.warn("LocalMessageBucketManager.loadMessage failed.", e);
			t.setStatus(e);
			Cat.logError(e);
		} finally {
			t.complete();
		}
		return null;
	}

	private void logStorageState(final MessageTree tree) {
		String domain = tree.getDomain();
		int size = tree.getBuffer().readableBytes();

		serverStateManager.addMessageSize(domain, size);
		if ((++total) % CatConstants.SUCCESS_COUNT == 0) {
			serverStateManager.addMessageDump(CatConstants.SUCCESS_COUNT);
		}
	}

	private List<String> listRelativeFiles(File baseFile) {
		List<String> paths = new ArrayList<String>();

		if (baseFile == null || !baseFile.exists()) {
			return paths;
		}

		try (Stream<Path> stream = Files.walk(baseFile.toPath())) {
			stream.filter(Files::isRegularFile)
			      .map(path -> relativePath(baseFile, path))
			      .forEach(paths::add);
		} catch (IOException e) {
			log.warn("LocalMessageBucketManager.listRelativeFiles failed.", e);
			Cat.logError(e);
		}
		return paths;
	}

	private String relativePath(File baseFile, Path path) {
		return baseFile.toPath().relativize(path).toString().replace(File.separatorChar, '/');
	}

	private boolean shouldUpload(String path) {
		long current = System.currentTimeMillis();
		long currentHour = current - current % TimeHelper.ONE_HOUR;
		long lastHour = currentHour - TimeHelper.ONE_HOUR;
		long nextHour = currentHour + TimeHelper.ONE_HOUR;
		SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd/HH");
		String currentHourStr = sdf.format(new Date(currentHour));
		String lastHourStr = sdf.format(new Date(lastHour));
		String nextHourStr = sdf.format(new Date(nextHour));

		int indexOf = path.indexOf(currentHourStr);
		int indexOfLast = path.indexOf(lastHourStr);
		int indexOfNext = path.indexOf(nextHourStr);

		if (indexOf > -1 || indexOfLast > -1 || indexOfNext > -1) {
			return false;
		}
		return true;
	}

	@Override
	public void storeMessage(final MessageTree tree, final MessageId id) {
		ensureInitialized();

		boolean errorFlag = true;
		int hash = Math.abs((id.getDomain() + '-' + id.getIpAddress()).hashCode());
		int index = (int) (hash % gzipThreads);
		MessageItem item = new MessageItem(tree, id);
		BlockingQueue<MessageItem> queue = messageQueues.get(index % (gzipThreads - 1));
		boolean result = queue.offer(item);

		if (result) {
			errorFlag = false;
		} else {
			if (fallbackQueue.offer(item)) {
				errorFlag = false;
			}
		}

		if (errorFlag) {
			serverStateManager.addMessageDumpLoss(1);
		}
		logStorageState(tree);
	}

	public class CloseBucketChecker implements Task {

		private void closeBuckets(final List<String> paths) {
			String ip = NetworkInterfaceManager.INSTANCE.getLocalHostAddress();

			for (String path : paths) {
				LocalMessageBucket bucket = buckets.remove(path);

				if (bucket != null) {
					try {
						bucket.close();
						Cat.logEvent("CloseBucket", ip);
					} catch (Exception e) {
						log.warn("Failed to close a resource in CloseBucketChecker.", e);
						Cat.logError(e);
					} finally {
						buckets.remove(path);
						releaseBucket(bucket);
					}
				}
			}
		}

		@Override
		public String getName() {
			return "LocalMessageBucketManager-CloseBucketChecker";
		}

		@Override
		public void run() {
			try {
				while (true) {
					Thread.sleep(TimeHelper.ONE_MINUTE);

					try {
						List<String> paths = findCloseBuckets();

						closeBuckets(paths);
					} catch (Exception e) {
						log.warn("findCloseBuckets failed in CloseBucketChecker.run.", e);
						Cat.logError(e);
					}
				}
			} catch (InterruptedException e) {
				log.warn("CloseBucketChecker.run interrupted.", e);
			}
		}

		@Override
		public void shutdown() {
		}
	}

	public class MessageGzip implements Task {

		public BlockingQueue<MessageItem> messageQueue;

		private int index;

		private int count = -1;

		public MessageGzip(BlockingQueue<MessageItem> messageQueue, int index) {
			this.messageQueue = messageQueue;
			this.index = index;
		}

		@Override
		public String getName() {
			return "Message-Gzip-" + index;
		}

		private void gzipMessage(MessageItem item) {
			try {
				MessageId id = item.getMessageId();
				String name = id.getDomain() + '-' + id.getIpAddress() + '-' + localIp;
				String path = pathBuilder.getLogviewPath(new Date(id.getTimestamp()), name);
				LocalMessageBucket bucket = buckets.get(path);

				if (bucket == null) {
					synchronized (buckets) {
						bucket = buckets.get(path);
						if (bucket == null) {
							bucket = createBucket(path);

							buckets.put(path, bucket);
						}
					}
				}

				DefaultMessageTree tree = (DefaultMessageTree) item.getTree();
				ByteBuf buf = tree.getBuffer();
				MessageBlock bolck = bucket.storeMessage(buf, id);

				if (bolck != null) {
					if (!messageBlocks.offer(bolck)) {
						serverStateManager.addBlockLoss(1);
						Cat.logEvent("DumpError", tree.getDomain());
					}
				}
			} catch (Throwable e) {
				log.warn("MessageGzip.gzipMessage failed.", e);
				Cat.logError(e);
			}
		}

		private void gzipMessageWithMonitor(MessageItem item) {
			Transaction t = Cat.newTransaction("Gzip", "Thread-" + index);
			t.setStatus(Transaction.SUCCESS);

			gzipMessage(item);
			t.complete();
		}

		@Override
		public void run() {
			try {
				while (true) {
					MessageItem item = messageQueue.poll(5, TimeUnit.MILLISECONDS);

					if (item != null) {
						count++;
						if (count % (10000) == 0) {
							gzipMessageWithMonitor(item);
						} else {
							gzipMessage(item);
						}
					}
				}
			} catch (InterruptedException e) {
				log.warn("MessageGzip.run interrupted.", e);
			}
		}

		@Override
		public void shutdown() {
		}
	}

	private LocalMessageBucket createBucket(String dataFile) throws Exception {
		if (bucketFactory == null) {
			throw new IllegalStateException("MessageBucketFactory is required for local message storage.");
		}
		LocalMessageBucket bucket = bucketFactory.createBucket(baseDir, dataFile);

		factoryBuckets.add(bucket);
		return bucket;
	}

	private void releaseBucket(LocalMessageBucket bucket) {
		if (factoryBuckets.remove(bucket)) {
			log.debug("Closed Spring-created local message storage bucket, bucket={}.", bucket);
		} else {
			log.debug("Closed externally-created local message storage bucket, bucket={}.", bucket);
		}
	}

}
