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
package com.dianping.cat.report.page.problem.transform;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.dianping.cat.consumer.problem.ProblemType;
import com.dianping.cat.consumer.problem.model.entity.Duration;
import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.transform.BaseVisitor;
import com.dianping.cat.helper.SortHelper;
import com.dianping.cat.report.page.problem.LongConfig;

import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class ProblemStatistics extends BaseVisitor {

	private Map<String, TypeStatistics> status = new TreeMap<String, TypeStatistics>(new Comparator<String>() {

		@Override
		public int compare(String str1, String str2) {
			if (str1.equals(str2)) {
				return 0;
			}
			if ("error".equals(str1)) {
				return -1;
			}
			if ("error".equals(str2)) {
				return 1;
			}
			if ("heartbeat".equals(str1)) {
				return 1;
			}
			if ("heartbeat".equals(str2)) {
				return -1;
			}
			return str1.compareTo(str2);
		}
	});

	@Setter
	@Accessors(chain = true)
	private boolean allIp = false;

	@Setter
	@Accessors(chain = true)
	private String ip = "";

	@Setter
	private List<String> ips;

	@Setter
	@Accessors(chain = true)
	private LongConfig longConfig = new LongConfig();

	private List<Duration> getDurationsByType(String type, Entity entity) {
		List<Duration> durations = new ArrayList<Duration>();
		if (ProblemType.LONG_URL.getName().equals(type)) {
			for (java.util.Map.Entry<Integer, Duration> temp : entity.getDurations().entrySet()) {
				if (temp.getKey() >= longConfig.getUrlThreshold()) {
					durations.add(temp.getValue());
				}
			}
		} else if (ProblemType.LONG_SQL.getName().equals(type)) {
			for (java.util.Map.Entry<Integer, Duration> temp : entity.getDurations().entrySet()) {
				if (temp.getKey() >= longConfig.getSqlThreshold()) {
					durations.add(temp.getValue());
				}
			}
		} else if (ProblemType.LONG_SERVICE.getName().equals(type)) {
			for (java.util.Map.Entry<Integer, Duration> temp : entity.getDurations().entrySet()) {
				if (temp.getKey() >= longConfig.getServiceThreshold()) {
					durations.add(temp.getValue());
				}
			}
		} else if (ProblemType.LONG_CALL.getName().equals(type)) {
			for (java.util.Map.Entry<Integer, Duration> temp : entity.getDurations().entrySet()) {
				if (temp.getKey() >= longConfig.getCallThreshold()) {
					durations.add(temp.getValue());
				}
			}
		} else if (ProblemType.LONG_CACHE.getName().equals(type)) {
			for (java.util.Map.Entry<Integer, Duration> temp : entity.getDurations().entrySet()) {
				if (temp.getKey() >= longConfig.getCacheThreshold()) {
					durations.add(temp.getValue());
				}
			}
		} else {
			durations.add(entity.getDurations().get(0));
		}
		return durations;
	}

	public List<String> getIps() {
		return ips;
	}

	public Map<String, TypeStatistics> getStatus() {
		return status;
	}

	private void statisticsDuration(Entity entity) {
		String type = entity.getType();
		String status = entity.getStatus();
		List<Duration> durations = getDurationsByType(type, entity);
		for (Duration duration : durations) {
			TypeStatistics statusValue = this.status.get(type);

			if (statusValue == null) {
				statusValue = new TypeStatistics(type);
				this.status.put(type, statusValue);
			}
			statusValue.statics(status, duration);
		}
	}

	@Override
	public void visitMachine(Machine machine) {
		if (allIp == true || ip.equals(machine.getIp())) {
			Collection<Entity> entities = machine.getEntities().values();

			for (Entity entity : entities) {
				statisticsDuration(entity);
			}
		}
	}

	@Accessors(chain = true)
	public static class StatusStatistics {
		@Setter
		private int count;

		@Setter
		private List<String> links = new ArrayList<String>();

		@Setter
		private String status;

		private StatusStatistics(String status) {
			this.status = status;
		}

		public void addLinks(String link) {
			links.add(link);
		}

		public int getCount() {
			return count;
		}

		public String getEncodeStatus() {
			try {
				return URLEncoder.encode(status, "utf-8");
			} catch (Exception e) {
				log.warn("StatusStatistics.getEncodeStatus failed.", e);
				return status;
			}
		}

		public List<String> getLinks() {
			return links;
		}

		public String getStatus() {
			return status;
		}

		public void statics(Duration duration) {
			count += duration.getCount();
			if (links.size() < 60) {
				links.addAll(duration.getMessages());
				if (links.size() > 60) {
					links = links.subList(0, 60);
				}
			}
		}
	}

	public static class TypeStatistics {
		@Setter
		@Accessors(chain = true)
		private int count;

		@Setter
		private Map<String, StatusStatistics> status = new LinkedHashMap<String, StatusStatistics>();

		@Setter
		@Accessors(chain = true)
		private String type;

		public TypeStatistics(String type) {
			this.type = type;
		}

		public int getCount() {
			return count;
		}

		public Map<String, StatusStatistics> getStatus() {
			Map<String, StatusStatistics> result = SortHelper
									.sortMap(status,	new Comparator<java.util.Map.Entry<String, StatusStatistics>>() {
										@Override
										public int compare(java.util.Map.Entry<String, StatusStatistics> o1,
																java.util.Map.Entry<String, StatusStatistics> o2) {
											return o2.getValue().getCount() - o1.getValue().getCount();
										}
									});
			return result;
		}

		public String getType() {
			return type;
		}

		public void statics(String status, Duration duration) {
			if (duration != null) {
				count += duration.getCount();

				StatusStatistics value = this.status.get(status);
				if (value == null) {
					value = new StatusStatistics(status);
					this.status.put(status, value);
				}
				value.statics(duration);
			}
		}
	}
}
