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
package com.dianping.cat.report.page.cache;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.helper.JsonBuilder;

import lombok.Setter;

public class CacheReport {

	private static final String ALL = "ALL";

	@Setter
	private String domain;

	@Setter
	private java.util.Date endTime;

	@Setter
	private Set<String> ips = new LinkedHashSet<String>();

	private Map<String, CacheNameItem> nameItems = new HashMap<String, CacheNameItem>();

	@Setter
	private String sortBy;

	@Setter
	private java.util.Date startTime;

	private Map<String, CacheTypeItem> typeItems = new HashMap<String, CacheTypeItem>();

	private Set<String> methods = new LinkedHashSet<String>();

	public void addNewNameItem(TransactionName transactionName, EventName eventName) {
		String arrays[] = transactionName.getId().split(":");
		String category = arrays[0];
		String method = "";

		if (arrays.length > 1) {
			method = firstLetterUpper(arrays[1]);
		}
		CacheNameItem item = nameItems.get(category);
		CacheNameItem all = nameItems.get(ALL);

		if (all == null) {
			all = new CacheNameItem();
			all.setName(new TransactionName(ALL));
			nameItems.put(ALL, all);
		}
		all.add(transactionName, eventName, method);

		if (item == null) {
			item = new CacheNameItem();
			item.setName(new TransactionName(category));
			nameItems.put(category, item);
		}
		item.add(transactionName, eventName, method);
		methods.add(method);
	}

	public void addNewTypeItem(TransactionType transactionType, EventType eventType) {
		String key = transactionType.getId();
		CacheTypeItem item = typeItems.get(key);

		if (item == null) {
			item = new CacheTypeItem();
			item.setType(transactionType);
			item.setMissed(eventType.getTotalCount());
			item.setHited(1 - (double) eventType.getTotalCount() / transactionType.getTotalCount());
			typeItems.put(key, item);
		}
	}

	private String firstLetterUpper(String input) {
		return input.substring(0, 1).toUpperCase() + input.substring(1);
	}

	public String getDomain() {
		return domain;
	}

	public java.util.Date getEndTime() {
		return endTime;
	}

	public Set<String> getIps() {
		return ips;
	}

	public Set<String> getMethods() {
		return methods;
	}

	public List<CacheNameItem> getNameItems() {
		List<CacheNameItem> result = new ArrayList<CacheNameItem>(nameItems.values());
		Collections.sort(result, new CacheNameItemCompator(sortBy));
		return result;
	}

	public java.util.Date getStartTime() {
		return startTime;
	}

	public List<CacheTypeItem> getTypeItems() {
		List<CacheTypeItem> result = new ArrayList<CacheTypeItem>(typeItems.values());
		Collections.sort(result, new CacheTypeItemCompator(sortBy));
		return result;
	}

	public String toString() {
		return new JsonBuilder().toJson(this);
	}

	public static class CacheNameItem {
		@Setter
		private double hited = 1;

		@Setter
		private long missed;

		private Map<String, Long> methodCounts = new HashMap<String, Long>();

		@Setter
		private TransactionName name;

		private String category;

		public void add(TransactionName transactionName, EventName eventName, String method) {
			long transactionTotalCount = transactionName.getTotalCount();

			name.setTotalCount(name.getTotalCount() + transactionTotalCount);
			name.setSum(name.getSum() + transactionName.getSum());
			name.setAvg((double) name.getSum() / name.getTotalCount());
			name.setTps(name.getTps() + transactionName.getTps());

			if (StringUtils.isNotEmpty(method)) {
				long total = incMethodCount(method, transactionTotalCount);

				if ("get".equalsIgnoreCase(method)) {
					missed = missed + eventName.getTotalCount();
					hited = 1 - (double) missed / total;
				}
			}
		}

		public String getCategory() {
			return category;
		}

		public double getHited() {
			return hited;
		}

		private Long getMethodCount(String field) {
			Long value = methodCounts.get(field);

			if (value == null) {
				value = Long.valueOf(0);

				methodCounts.put(field, value);
			}
			return value;
		}

		public Map<String, Long> getMethodCounts() {
			return methodCounts;
		}

		public long getMissed() {
			return missed;
		}

		public TransactionName getName() {
			return name;
		}

		private long incMethodCount(String method, Long value) {
			Long source = getMethodCount(method);
			long result = source + value;

			methodCounts.put(method, result);
			return result;
		}
	}

	public static class CacheNameItemCompator implements Comparator<CacheNameItem> {

		private String sort;

		private CacheNameItemCompator(String sort) {
			this.sort = sort;
		}

		@Override
		public int compare(CacheNameItem o1, CacheNameItem o2) {
			if (o1.getName().getId() != null && o1.getName().getId().startsWith(ALL)) {
				return -1;
			}
			if (o2.getName().getId() != null && o2.getName().getId().startsWith(ALL)) {
				return 1;
			}
			if (sort.equals("total")) {
				long result = o2.getName().getTotalCount() - o1.getName().getTotalCount();

				return result == 0 ? 0 : (result > 0 ? 1 : -1);
			} else if (sort.equals("missed")) {
				long result = o2.getMissed() - o1.getMissed();

				return result == 0 ? 0 : (result > 0 ? 1 : -1);
			} else if (sort.equals("hitPercent")) {
				double result = o1.getHited() * 1000 - o2.getHited() * 1000;

				return result == 0 ? 0 : (result > 0 ? 1 : -1);
			} else if (sort.equals("avg")) {
				double result = o2.getName().getAvg() * 1000 - o1.getName().getAvg() * 1000;

				return result == 0 ? 0 : (result > 0 ? 1 : -1);
			} else if (sort.equals("name")) {
				return o1.getName().getId().compareTo(o2.getName().getId());
			} else {
				long result = o2.getMethodCount(sort) - o1.getMethodCount(sort);

				return result == 0 ? 0 : (result > 0 ? 1 : -1);
			}
		}
	}

	public static class CacheTypeItem {
		@Setter
		private double hited;

		@Setter
		private long missed;

		@Setter
		private TransactionType type;

		public double getHited() {
			return hited;
		}

		public long getMissed() {
			return missed;
		}

		public TransactionType getType() {
			return type;
		}

	}

	public static class CacheTypeItemCompator implements Comparator<CacheTypeItem> {

		private String sort;

		private CacheTypeItemCompator(String sort) {
			this.sort = sort;
		}

		@Override
		public int compare(CacheTypeItem o1, CacheTypeItem o2) {
			if (sort.equals("total")) {
				return (int) (o2.getType().getTotalCount() - o1.getType().getTotalCount());
			} else if (sort.equals("missed")) {
				return (int) (o2.getMissed() - o1.getMissed());
			} else if (sort.equals("hitPercent")) {
				return (int) (o1.getHited() * 1000 - o2.getHited() * 1000);
			} else if (sort.equals("avg")) {
				return (int) (o2.getType().getAvg() * 1000 - o1.getType().getAvg() * 1000);
			} else if (sort.equals("type")) {
				return o1.getType().getId().compareTo(o2.getType().getId());
			}
			return 0;
		}
	}
}
