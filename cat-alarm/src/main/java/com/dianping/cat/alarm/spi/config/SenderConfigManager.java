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
package com.dianping.cat.alarm.spi.config;

import java.util.List;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Component;

import com.dianping.cat.Cat;
import com.dianping.cat.alarm.sender.entity.Par;
import com.dianping.cat.alarm.sender.entity.Sender;
import com.dianping.cat.alarm.sender.entity.SenderConfig;
import com.dianping.cat.alarm.sender.transform.DefaultSaxParser;
import com.dianping.cat.config.content.ContentFetcher;
import com.dianping.cat.mybatis.data.ConfigDO;
import com.dianping.cat.mybatis.ConfigRepository;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class SenderConfigManager {
	private static final String CONFIG_NAME = "senderConfig";

	@Resource
	private ConfigRepository configRepository;

	@Setter
	@Accessors(prefix = "content")
	@Resource
	private ContentFetcher contentFetcher;

	private long configId;

	private SenderConfig senderConfig;

	private volatile boolean initialized;

	public void setConfigDao(ConfigRepository configDao) {
		configRepository = configDao;
	}

	public SenderConfig getConfig() {
		ensureInitialized();
		return senderConfig;
	}

	@PostConstruct
	public void initialize() {
		if (initialized) {
			return;
		}
		synchronized (this) {
			if (initialized) {
				return;
			}
			try {
				ConfigDO config = configRepository.findByName(CONFIG_NAME);
				String content = config.getContent();

				senderConfig = DefaultSaxParser.parse(content);
				configId = config.getId();
				log.info("Loaded sender config from repository, configId={}.", configId);
			} catch (EmptyResultDataAccessException e) {
				log.warn("Sender config is missing in repository, loading default content from fetcher.", e);

				try {
					String content = contentFetcher.getConfigContent(CONFIG_NAME);
					ConfigDO config = configRepository.createLocal();

					config.setName(CONFIG_NAME);
					config.setContent(content);
					configRepository.insert(config);

					senderConfig = DefaultSaxParser.parse(content);
					configId = config.getId();
					log.info("Initialized sender config from default content, configId={}.", configId);
				} catch (Exception ex) {
					log.error("Unable to initialize sender config from default content.", ex);
					Cat.logError(ex);
				}
			} catch (Exception e) {
				log.error("Unable to load sender config from repository.", e);
				Cat.logError(e);
			}
			if (senderConfig == null) {
				senderConfig = new SenderConfig();
				log.warn("Sender config is empty after initialization, using a new empty config.");
			}
			initialized = true;
		}
	}

	private void ensureInitialized() {
		if (!initialized) {
			initialize();
		}
	}

	public boolean insert(Sender sender) {
		ensureInitialized();
		senderConfig.getSenders().put(sender.getId(), sender);

		return storeConfig();
	}

	public boolean insert(String xml) {
		ensureInitialized();
		try {
			senderConfig = DefaultSaxParser.parse(xml);

			return storeConfig();
		} catch (Exception e) {
			log.error("Unable to parse sender config xml for insert. xmlLength={}.", xml == null ? 0 : xml.length(), e);
			Cat.logError(e);
			return false;
		}
	}

	private final String join(String[] array, String separator) {
		StringBuilder sb = new StringBuilder(1024);
		boolean first = true;

		for (String item : array) {
			if (first) {
				first = false;
			} else {
				sb.append(separator);
			}

			sb.append(item);
		}

		return sb.toString();
	}

	public String queryParString(Sender sender) {
		List<Par> pars = sender.getPars();
		String[] s = new String[pars.size()];
		int i = 0;

		for (Par par : pars) {
			s[i++] = par.getId();
		}
		return join(s, "&");
	}

	public Sender querySender(String id) {
		ensureInitialized();
		return senderConfig.getSenders().get(id);
	}

	public boolean remove(String id) {
		ensureInitialized();
		senderConfig.removeSender(id);

		return storeConfig();
	}

	private boolean storeConfig() {
		synchronized (this) {
			try {
				ConfigDO config = configRepository.createLocal();

				config.setId(configId);
				config.setName(CONFIG_NAME);
				config.setContent(senderConfig.toString());
				configRepository.updateByPK(config);
				log.info("Stored sender config, configId={}, senderCount={}.", configId,
						senderConfig.getSenders().size());
			} catch (Exception e) {
				log.error("Unable to store sender config, configId={}.", configId, e);
				Cat.logError(e);
				return false;
			}
		}
		return true;
	}

}
