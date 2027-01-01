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

import java.io.IOException;
import java.text.MessageFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import org.apache.hadoop.fs.PathFilter;

import com.dianping.cat.Cat;
import com.dianping.cat.helper.TimeHelper;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class HdfsMessageConsumerFinder implements MessageConsumerFinder {

	@Setter
	private HdfsSystemManager fileSystemManager;

	private Map<String, Set<String>> caches = new HashMap<String, Set<String>>();

	@Override
	public Set<String> findConsumerIps(final String domain, int hour) {
		String key = domain + '-' + hour;
		Set<String> ips = caches.get(key);

		if (ips == null) {
			synchronized (caches) {
				ips = caches.get(key);

				if (ips == null) {
					ips = findfromHdfs(domain, hour);
					caches.put(key, ips);
				}
			}
		}

		return ips;
	}

	private Set<String> findfromHdfs(final String domain, int hour) {
		Date start = new Date(hour * TimeHelper.ONE_HOUR);
		MessageFormat format = new MessageFormat("/{0,date,yyyyMMdd}/{0,date,HH}");
		String parent = fileSystemManager.getBaseDir() + format.format(new Object[] { start });

		FileSystem fs;

		try {
			fs = fileSystemManager.getFileSystem();
		} catch (IOException e) {
			log.warn("HdfsMessageConsumerFinder.findfromHdfs failed.", e);
			Cat.logError(e);
			return null;
		}

		final Set<String> result = new HashSet<String>();

		try {
			final Path basePath = new Path(parent);

			if (fs != null) {
				fs.listStatus(basePath, new PathFilter() {
					@Override
					public boolean accept(Path p) {
						String name = p.getName();

						if (name.contains(domain) && name.endsWith(".dat")) {
							int start = name.lastIndexOf('-');
							int end = name.length() - 4;

							result.add(name.substring(start + 1, end));
						}
						return false;
					}
				});
			}
		} catch (IOException e) {
			log.warn("HdfsMessageConsumerFinder.findfromHdfs failed.", e);
			Cat.logError(e);
		}
		return result;
	}

}
