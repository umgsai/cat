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
package com.dianping.cat.message.storage.hdfs;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;

import io.netty.buffer.ByteBuf;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.CodecHandler;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class HdfsBucketManager {

	@Setter
	private ServerConfigManager configManager;

	@Setter
	private HdfsSystemManager fileSystemManager;

	@Setter
	private MessageConsumerFinder consumerFinder;

	@Setter
	private com.dianping.cat.message.storage.BucketFactory bucketFactory;

	private Map<String, HdfsBucket> buckets = new LinkedHashMap<String, HdfsBucket>() {

		private static final long serialVersionUID = 1L;

		@Override
		protected boolean removeEldestEntry(Entry<String, HdfsBucket> eldest) {
			return size() > 1000;
		}
	};

	public void initialize() {
	}

	public MessageTree loadMessage(MessageId id) {
		if (configManager.isHdfsOn()) {
			Transaction t = Cat.newTransaction("Hdfs", getClass().getSimpleName());
			t.setStatus(Message.SUCCESS);

			try {
				Set<String> ips = consumerFinder.findConsumerIps(id.getDomain(), id.getHour());

				t.addData(ips.toString());

				return readMessage(id, ips);
			} catch (RuntimeException e) {
				log.warn("HdfsBucketManager.loadMessage failed.", e);
				t.setStatus(e);
				Cat.logError(e);
				throw e;
			} catch (Exception e) {
				log.warn("HdfsBucketManager.loadMessage failed.", e);
				t.setStatus(e);
				Cat.logError(e);
			} finally {
				t.complete();
			}
		}
		return null;
	}

	private MessageTree readMessage(MessageId id, Set<String> ips) {
		for (String ip : ips) {
			String domain = id.getDomain();
			int hour = id.getHour();
			String key = domain + '-' + ip + '-' + hour;

			try {
				HdfsBucket bucket = buckets.get(key);

				if (bucket == null) {
					synchronized (buckets) {
						bucket = buckets.get(key);

						if (bucket == null) {
							bucket = createBucket(domain, ip, hour);
							buckets.put(key, bucket);
						}
					}
				}

				if (bucket != null) {
					ByteBuf data = bucket.get(id);

					if (data != null) {
						MessageTree tree = CodecHandler.decode(data);

						if (tree.getMessageId().equals(id.toString())) {
							return tree;
						}
					}
				}
			} catch (Exception e) {
				log.warn("HdfsBucketManager.readMessage failed.", e);
				Cat.logError(e);
			}
		}
		return null;
	}

	private HdfsBucket createBucket(String domain, String ip, int hour) throws Exception {
		if (bucketFactory == null) {
			throw new IllegalStateException("BucketFactory is required for HDFS message storage.");
		}
		return (HdfsBucket) bucketFactory.createBucket(domain, ip, hour, false);
	}

}
