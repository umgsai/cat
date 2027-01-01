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
package com.dianping.cat.hadoop.hdfs;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.PathBuilder;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.internal.DefaultTransaction;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.storage.MessageBucket;
import com.dianping.cat.message.storage.MessageBucketManager;
import com.dianping.cat.message.tree.MessageId;

import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.PathFilter;
import org.apache.commons.lang3.tuple.Pair;
import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class HdfsMessageBucketManager implements MessageBucketManager {

	public static final String ID = "hdfs";

	public static final String HDFS_BUCKET = "HdfsMessageBucket";

	public static final String HARFS_BUCKET = "HarfsMessageBucket";

	private FileSystemManager fileSystemManager;

	@Setter
	private PathBuilder pathBuilder;

	@Setter
	private ServerConfigManager serverConfigManager;

	@Setter
	private HdfsMessageBucketFactory bucketFactory;

	private Map<String, MessageBucket> buckets = new ConcurrentHashMap<String, MessageBucket>();

	@Override
	public void archive(long startTime) {
		throw new RuntimeException("not support in hdfs message bucket manager");
	}

	private void closeIdleBuckets() throws IOException {
		long now = System.currentTimeMillis();
		long hour = 3600 * 1000L;
		Set<String> closed = new HashSet<String>();

		for (Map.Entry<String, MessageBucket> entry : buckets.entrySet()) {
			MessageBucket bucket = entry.getValue();

			if (now - bucket.getLastAccessTime() >= hour) {
				try {
					bucket.close();
					closed.add(entry.getKey());
				} catch (Exception e) {
					log.warn("Failed to close a resource in HdfsMessageBucketManager.", e);
					Cat.logError(e);
				}
			}
		}
		for (String close : closed) {
			buckets.remove(close);
		}
	}

	private List<String> filterFiles(FileSystem fs, MessageId id, final String base, final String path) {
		final List<String> paths = new ArrayList<String>();

		try {
			final Path basePath = new Path(base + path);
			final String key = id.getDomain() + '-' + id.getIpAddress();

			if (fs != null) {
				fs.listStatus(basePath, new PathFilter() {
					@Override
					public boolean accept(Path p) {
						String name = p.getName();

						if (name.contains(key) && !name.endsWith(".idx")) {
							paths.add(path + name);
						}
						return false;
					}
				});
			}
		} catch (IOException e) {
			log.warn("HdfsMessageBucketManager.filterFiles failed.", e);
			Cat.logError(e);
		}
		return paths;
	}

	public void initialize() {
		if (serverConfigManager.isHdfsOn()) {
			Threads.forGroup("cat").start(new IdleChecker());
		}
	}

	private Pair<List<String>, String> loadFileFromHar(MessageId id, Date date) throws IOException {
		FileSystem fs = fileSystemManager.getHarFileSystem(ServerConfigManager.DUMP_DIR, date);
		List<String> paths = filterFiles(fs, id, ".", "");

		return Pair.of(paths, HARFS_BUCKET);
	}

	private Pair<List<String>, String> loadFileFromHdfs(MessageId id, Date date) throws IOException {
		StringBuilder sb = new StringBuilder();
		String p = pathBuilder.getLogviewPath(date, "");
		FileSystem fs = fileSystemManager.getFileSystem(ServerConfigManager.DUMP_DIR, sb);

		List<String> paths = filterFiles(fs, id, sb.toString(), p);

		return Pair.of(paths, HDFS_BUCKET);
	}

	@Override
	public MessageTree loadMessage(String messageId) {
		if (!serverConfigManager.isHdfsOn()) {
			return null;
		}

		Transaction t = Cat.newTransaction("BucketService", getClass().getSimpleName());
		t.setStatus(Message.SUCCESS);

		try {
			MessageId id = MessageId.parse(messageId);
			Date date = new Date(id.getTimestamp());
			Pair<List<String>, String> pair = null;

			if (serverConfigManager.isHarMode()) {
				pair = loadFileFromHar(id, date);
			}

			if (pair == null || pair.getKey().isEmpty()) {
				pair = loadFileFromHdfs(id, date);
			}

			((DefaultTransaction) t).setName(pair.getValue());
			t.addData(pair.getKey().toString());

			return readMessage(messageId, date, t, pair.getKey());
		} catch (RuntimeException e) {
			log.warn("HdfsMessageBucketManager.loadMessage failed.", e);
			t.setStatus(e);
			Cat.logError(e);
			throw e;
		} catch (Exception e) {
			log.warn("HdfsMessageBucketManager.loadMessage failed.", e);
			t.setStatus(e);
			Cat.logError(e);
		} finally {
			t.complete();
		}
		return null;
	}

	private MessageTree readMessage(String messageId, Date date, Transaction t, List<String> paths) {
		for (String dataFile : paths) {
			try {
				String type = t.getName();
				StringBuilder sb = new StringBuilder();

				sb.append(type).append("-").append(date.toString()).append("-").append(dataFile);
				String bKey = sb.toString();

				Cat.logEvent(type, bKey);
				MessageBucket bucket = buckets.get(bKey);

				if (bucket == null) {
					bucket = createBucket(type, dataFile, date);
					buckets.put(bKey, bucket);
				}

				MessageTree tree = bucket.findById(messageId);

				if (tree != null && tree.getMessageId().equals(messageId)) {
					t.addData("path", dataFile);
					return tree;
				}
			} catch (Exception e) {
				log.warn("HdfsMessageBucketManager.readMessage failed.", e);
				t.setStatus(e);
				Cat.logError(e);
			}
		}
		return null;
	}

	private MessageBucket createBucket(String type, String dataFile, Date date) throws IOException {
		if (bucketFactory == null) {
			throw new IllegalStateException("HdfsMessageBucketFactory is required for HDFS logview storage.");
		}
		return bucketFactory.createBucket(type, dataFile, date);
	}

	public void setFileSystemManager(FileSystemManager manager) {
		fileSystemManager = manager;
	}

	@Override
	public void storeMessage(MessageTree tree, MessageId id) {
		throw new UnsupportedOperationException("Not supported by HDFS!");
	}

	class IdleChecker implements Task {
		@Override
		public String getName() {
			return "HdfsMessageBucketManager-IdleChecker";
		}

		@Override
		public void run() {
			try {
				while (true) {
					Thread.sleep(60 * 1000L); // 1 minute

					try {
						closeIdleBuckets();
					} catch (IOException e) {
						log.warn("closeIdleBuckets failed in IdleChecker.run.", e);
						Cat.logError(e);
					}
				}
			} catch (InterruptedException e) {
				log.warn("IdleChecker.run interrupted.", e);
			}
		}

		@Override
		public void shutdown() {
		}
	}
}
