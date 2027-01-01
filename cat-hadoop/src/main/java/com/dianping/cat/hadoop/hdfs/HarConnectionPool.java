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

import java.io.IOException;
import java.net.URI;
import java.text.MessageFormat;
import java.util.Date;
import java.util.HashSet;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.HarFileSystem;
import org.apache.commons.lang3.tuple.MutablePair;
import org.apache.commons.lang3.tuple.Pair;
import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.helper.TimeHelper;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class HarConnectionPool {

	private ServerConfigManager serverConfigManager;

	private MessageFormat format = new MessageFormat("{0}/{1}/{2,date,yyyyMMdd}/{2,date,HH}.har");

	private Map<String, Pair<HarFileSystem, Long>> hars = new ConcurrentHashMap<String, Pair<HarFileSystem, Long>>();

	public HarConnectionPool(ServerConfigManager manager) {
		serverConfigManager = manager;
	}

	private void closeIdleHarfs() throws IOException {
		long now = System.currentTimeMillis();
		Set<String> closed = new HashSet<String>();

		for (Entry<String, Pair<HarFileSystem, Long>> entry : hars.entrySet()) {
			Pair<HarFileSystem, Long> pair = entry.getValue();

			if (now - pair.getValue() >= TimeHelper.ONE_HOUR) {
				try {
					closed.add(entry.getKey());
				} catch (Exception e) {
					log.warn("HarConnectionPool.closeIdleHarfs failed.", e);
					Cat.logError(e);
				}
			}
		}
		for (String close : closed) {
			hars.remove(close);
			Cat.logEvent("HarConnClose", close);
		}
	}

	public HarFileSystem getHarfsConnection(String id, Date date, FileSystem fs) throws IOException {
		String serverUri = serverConfigManager.getHarfsServerUri(id);
		String baseUri = serverConfigManager.getHarfsBaseDir(id);
		String harUri = format.format(new Object[] { serverUri, baseUri, date });
		Pair<HarFileSystem, Long> har = hars.get(harUri);
		long current = System.currentTimeMillis();

		if (har == null) {
			synchronized (this) {
				if (har == null) {

					URI uri = URI.create(harUri);
					HarFileSystem harfs = new HarFileSystem(fs);

					try {
						harfs.initialize(uri, harfs.getConf());
						har = MutablePair.of(harfs, current);

						hars.put(harUri, har);
					} catch (IOException e) {
						log.warn("HarConnectionPool.getHarfsConnection failed.", e);
					}
				}
			}
		}

		if (har != null) {
			har.setValue(current);
			return har.getKey();
		} else {
			return null;
		}
	}

	public void initialize() {
		Threads.forGroup("cat").start(new IdleChecker());
	}

	class IdleChecker implements Task {
		@Override
		public String getName() {
			return "HarConnectionPool-IdleChecker";
		}

		@Override
		public void run() {
			try {
				while (true) {
					Thread.sleep(60 * 1000L); // 1 minute

					try {
						closeIdleHarfs();
					} catch (IOException e) {
						log.warn("closeIdleHarfs failed in IdleChecker.run.", e);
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
