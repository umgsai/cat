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
package com.dianping.cat.message.storage;

import java.io.File;
import java.io.IOException;

import com.dianping.cat.message.storage.internals.DefaultByteBufCache;
import com.dianping.cat.message.storage.internals.DefaultStorageConfiguration;
import com.dianping.cat.message.storage.local.LocalFileBuilder;
import com.dianping.cat.message.storage.local.LocalIndex;
import com.dianping.cat.message.storage.local.LocalIndexManager;
import com.dianping.cat.message.storage.local.LocalTokenMapping;
import com.dianping.cat.message.storage.local.LocalTokenMappingManager;

public class LocalStorageTestSupport {
	private final DefaultByteBufCache byteBufCache;

	private final DefaultStorageConfiguration config;

	private final LocalIndexManager indexManager;

	private final LocalFileBuilder pathBuilder;

	private final LocalTokenMappingManager tokenMappingManager;

	public LocalStorageTestSupport(File baseDir) {
		config = new DefaultStorageConfiguration();
		config.setBaseDataDir(baseDir);

		pathBuilder = new LocalFileBuilder();
		pathBuilder.setConfig(config);

		byteBufCache = new DefaultByteBufCache();
		byteBufCache.initialize();

		tokenMappingManager = new LocalTokenMappingManager();
		tokenMappingManager.setTokenMappingFactory(this::createTokenMapping);

		indexManager = new LocalIndexManager();
		indexManager.setPathBuilder(pathBuilder);
		indexManager.setIndexFactory(this::createIndex);
	}

	private Index createIndex(String domain, String ip, int hour) throws IOException {
		LocalIndex index = new LocalIndex();

		index.setPathBuilder(pathBuilder);
		index.setBufCache(byteBufCache);
		index.setTokenMappingManager(tokenMappingManager);
		index.initialize(domain, ip, hour);
		return index;
	}

	public TokenMapping createTokenMapping(int hour, String ip) throws IOException {
		LocalTokenMapping mapping = new LocalTokenMapping();

		mapping.setPathBuilder(pathBuilder);
		mapping.open(hour, ip);
		return mapping;
	}

	PathBuilder getPathBuilder() {
		return pathBuilder;
	}

	public IndexManager getIndexManager() {
		return indexManager;
	}

	public TokenMappingManager getTokenMappingManager() {
		return tokenMappingManager;
	}
}
