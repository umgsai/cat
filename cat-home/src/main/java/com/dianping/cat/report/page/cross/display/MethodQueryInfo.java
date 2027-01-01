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
package com.dianping.cat.report.page.cross.display;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.consumer.cross.model.entity.Name;

import lombok.Setter;
import lombok.experimental.Accessors;

public class MethodQueryInfo {

	public Map<String, Item> m_items = new HashMap<String, Item>();

	public void add(String remoteIp, String currentRole, String domain, String method, Name name) {
		String key = remoteIp + ":" + currentRole + ":" + method;
		Item item = m_items.get(key);

		if (item == null) {
			item = new Item();
			item.setDomain(domain).setIp(remoteIp).setType(currentRole).setMethod(method);

			m_items.put(key, item);
		}
		item.mergeName(name);
	}

	public List<Item> getItems() {
		return new ArrayList<Item>(m_items.values());
	}

	@Accessors(chain = true)
	public static class Item {

		@Setter
		private String ip;

		@Setter
		private String domain;

		@Setter
		private String method;

		@Setter
		private String type;

		@Setter
		private double avg;

		@Setter
		private long failureCount;

		@Setter
		private double failurePercent;

		@Setter
		private double sum;

		@Setter
		private long totalCount;

		@Setter
		private double tps;

		public double getAvg() {
			return avg;
		}

		public String getDomain() {
			return domain;
		}

		public long getFailureCount() {
			return failureCount;
		}

		public double getFailurePercent() {
			return failurePercent;
		}

		public String getIp() {
			return ip;
		}

		public String getMethod() {
			return method;
		}

		public double getSum() {
			return sum;
		}

		public long getTotalCount() {
			return totalCount;
		}

		public double getTps() {
			return tps;
		}

		public String getType() {
			return type;
		}

		public void mergeName(Name name) {
			totalCount += name.getTotalCount();
			failureCount += name.getFailCount();
			sum += name.getSum();

			if (totalCount > 0) {
				avg = sum / (double) totalCount;
				failurePercent = (double) failureCount / (double) totalCount;
			}
		}
	}

}
