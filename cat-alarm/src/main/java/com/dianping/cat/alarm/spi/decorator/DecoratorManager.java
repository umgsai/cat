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
package com.dianping.cat.alarm.spi.decorator;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.collections.CollectionUtils;
import org.apache.commons.collections.MapUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.tuple.Pair;
import org.springframework.stereotype.Component;

import com.dianping.cat.alarm.spi.AlertEntity;
import com.dianping.cat.alarm.spi.AlertType;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class DecoratorManager {
	@Resource
	private List<Decorator> decoratorList = Collections.emptyList();

	private Map<String, Decorator> decorators;

	private volatile boolean initialized;

	public Pair<String, String> generateTitleAndContent(AlertEntity alert) {
		ensureInitialized();
		AlertType alertType = alert.getType();
		Decorator decorator = decorators.get(alertType.getName());

		if (decorator != null) {
			String title = decorator.generateTitle(alert);
			String content = decorator.generateContent(alert);

			return Pair.of(title, content);
		} else {
			log.error("Alert decorator is not configured, alertType={}, availableDecorators={}.", alertType.getName(),
			      decorators.keySet());
			throw new RuntimeException("error alert type:" + alert.getType());
		}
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
			if (decorators == null) {
				decorators = buildDecorators(decoratorList);
			} else {
				decorators = copyDecorators(decorators);
			}
			if (decorators.isEmpty()) {
				log.warn("Alert decorator manager has no configured decorators.");
			} else {
				log.info("Initialized alert decorator manager from Spring injection, decoratorKeys={}.",
				      decorators.keySet());
			}
			initialized = true;
		}
	}

	private void ensureInitialized() {
		if (!initialized) {
			initialize();
		}
	}

	private Map<String, Decorator> buildDecorators(List<Decorator> decoratorList) {
		Map<String, Decorator> result = new LinkedHashMap<String, Decorator>();

		if (CollectionUtils.isEmpty(decoratorList)) {
			return result;
		}
		for (Decorator decorator : decoratorList) {
			if (decorator == null) {
				continue;
			}
			String id = decorator.getId();

			if (StringUtils.isEmpty(id)) {
				log.warn("Ignore alert decorator without id, decoratorClass={}.", decorator.getClass().getName());
				continue;
			}
			Decorator previous = result.put(id, decorator);

			if (previous != null) {
				log.warn("Duplicate alert decorator id detected, id={}, previousClass={}, currentClass={}.", id,
				      previous.getClass().getName(), decorator.getClass().getName());
			}
		}
		return result;
	}

	private Map<String, Decorator> copyDecorators(Map<String, Decorator> decorators) {
		if (MapUtils.isEmpty(decorators)) {
			return new LinkedHashMap<String, Decorator>();
		}
		return new LinkedHashMap<String, Decorator>(decorators);
	}

	public void setDecorators(Map<String, Decorator> decorators) {
		this.decorators = copyDecorators(decorators);
		log.info("Configured alert decorators from Spring, decoratorKeys={}.", this.decorators.keySet());
	}

	public Map<String, Decorator> getDecorators() {
		ensureInitialized();
		return Collections.unmodifiableMap(decorators);
	}

}
