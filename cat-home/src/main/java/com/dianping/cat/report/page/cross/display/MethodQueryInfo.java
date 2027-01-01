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

	@Accessors(chain = true, prefix = "m_")
	public static class Item {

		@Setter
		private String m_ip;

		@Setter
		private String m_domain;

		@Setter
		private String m_method;

		@Setter
		private String m_type;

		@Setter
		private double m_avg;

		@Setter
		private long m_failureCount;

		@Setter
		private double m_failurePercent;

		@Setter
		private double m_sum;

		@Setter
		private long m_totalCount;

		@Setter
		private double m_tps;

		public double getAvg() {
			return m_avg;
		}

		public String getDomain() {
			return m_domain;
		}

		public long getFailureCount() {
			return m_failureCount;
		}

		public double getFailurePercent() {
			return m_failurePercent;
		}

		public String getIp() {
			return m_ip;
		}

		public String getMethod() {
			return m_method;
		}

		public double getSum() {
			return m_sum;
		}

		public long getTotalCount() {
			return m_totalCount;
		}

		public double getTps() {
			return m_tps;
		}

		public String getType() {
			return m_type;
		}

		public void mergeName(Name name) {
			m_totalCount += name.getTotalCount();
			m_failureCount += name.getFailCount();
			m_sum += name.getSum();

			if (m_totalCount > 0) {
				m_avg = m_sum / (double) m_totalCount;
				m_failurePercent = (double) m_failureCount / (double) m_totalCount;
			}
		}
	}

}
