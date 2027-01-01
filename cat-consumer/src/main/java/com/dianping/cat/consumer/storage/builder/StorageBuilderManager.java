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
package com.dianping.cat.consumer.storage.builder;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Component;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class StorageBuilderManager {
	@Resource
	private List<StorageBuilder> storageBuilderList = Collections.emptyList();

	private Map<String, StorageBuilder> storageBuilders;

	private volatile boolean initialized;

	public List<String> getDefaultMethods(String type) {
		ensureInitialized();

		StorageBuilder storageBuilder = storageBuilders.get(type);

		if (storageBuilder != null) {
			return storageBuilder.getDefaultMethods();
		} else {
			return Collections.emptyList();
		}
	}

	public StorageBuilder getStorageBuilder(String type) {
		ensureInitialized();

		return storageBuilders.get(type);
	}

	private void ensureInitialized() {
		if (!initialized) {
			initialize();
		}
	}

	private Map<String, StorageBuilder> buildStorageBuilders(List<StorageBuilder> builders) {
		Map<String, StorageBuilder> result = new LinkedHashMap<String, StorageBuilder>();

		if (CollectionUtils.isEmpty(builders)) {
			return result;
		}
		for (StorageBuilder builder : builders) {
			if (builder == null) {
				continue;
			}
			String type = builder.getType();

			if (StringUtils.isEmpty(type)) {
				log.warn("Ignore storage builder without type, builderClass={}.", builder.getClass().getName());
				continue;
			}
			StorageBuilder previous = result.put(type, builder);

			if (previous != null) {
				log.warn("Duplicate storage builder type detected, type={}, previousClass={}, currentClass={}.", type,
				      previous.getClass().getName(), builder.getClass().getName());
			}
		}
		return result;
	}

	@PostConstruct
	public synchronized void initialize() {
		if (initialized) {
			return;
		}
		if (storageBuilders == null) {
			storageBuilders = buildStorageBuilders(storageBuilderList);
		} else {
			storageBuilders = new LinkedHashMap<String, StorageBuilder>(storageBuilders);
		}
		if (storageBuilders.isEmpty()) {
			log.warn("Storage builder manager has no configured builders, keep empty builder map.");
		} else {
			log.info("Initialized storage builder manager, builderTypes={}.", storageBuilders.keySet());
		}
		initialized = true;
	}

	public void setStorageBuilders(Map<String, StorageBuilder> storageBuilders) {
		if (MapUtils.isEmpty(storageBuilders)) {
			this.storageBuilders = new LinkedHashMap<String, StorageBuilder>();
		} else {
			this.storageBuilders = new LinkedHashMap<String, StorageBuilder>(storageBuilders);
		}
	}

}
