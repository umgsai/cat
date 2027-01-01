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

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.JavaThread;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.entity.Segment;
import com.dianping.cat.consumer.problem.model.transform.BaseVisitor;
import com.dianping.cat.helper.SortHelper;

import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Accessors(chain = true)
public class DetailStatistics extends BaseVisitor {

	@Setter
	private String groupName;

	@Setter
	private String ip = "";

	@Setter
	private int minute;

	private Map<String, TypeStatistics> status = new TreeMap<String, TypeStatistics>();

	@Setter
	private String threadId;

	public Map<String, TypeStatistics> getStatus() {
		return status;
	}

	public String getSubTitle() {
		StringBuilder sb = new StringBuilder();
		if (StringUtils.isEmpty(threadId) && StringUtils.isEmpty(groupName)) {
			return "All Thread Groups";
		} else if (StringUtils.isNotEmpty(groupName) && StringUtils.isEmpty(threadId)) {
			return "All Threads in Group:" + groupName;
		} else if (StringUtils.isNotEmpty(groupName) && StringUtils.isNotEmpty(threadId)) {
			return "Thread :" + threadId;
		}
		return sb.toString();
	}

	public String getUrl() {
		StringBuilder sb = new StringBuilder();
		if (StringUtils.isNotEmpty(groupName)) {
			sb.append("&group=").append(groupName);
		}
		if (StringUtils.isNotEmpty(threadId)) {
			sb.append("&thread=").append(threadId);
		}
		return sb.toString();
	}

	private boolean isContents(String groupName, String threadId) {
		if (this.groupName != null && this.groupName.equals(groupName) == false) {
			return false;
		}
		if (this.threadId != null && this.threadId.equals(threadId) == false) {
			return false;
		}
		return true;
	}

	private void statisticsSegment(Segment segment, String type, String status) {
		TypeStatistics statusValue = this.status.get(type);

		if (statusValue == null) {
			statusValue = new TypeStatistics(type);
			this.status.put(type, statusValue);
		}
		statusValue.statics(status, segment);
	}

	@Override
	public void visitMachine(Machine machine) {
		if (machine.getIp().equals(ip)) {
			Collection<Entity> entities = machine.getEntities().values();

			for (Entity entity : entities) {
				Map<String, JavaThread> threads = entity.getThreads();

				for (JavaThread thread : threads.values()) {
					String threadId = thread.getId();
					String groupName = thread.getGroupName();

					if (isContents(groupName, threadId)) {
						Segment segment = thread.getSegments().get(minute);

						if (segment != null) {
							statisticsSegment(segment, entity.getType(), entity.getStatus());
						}
					}
				}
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

		public String getEncodeStatus() {
			try {
				return URLEncoder.encode(status, "utf-8");
			} catch (Exception e) {
				log.warn("StatusStatistics.getEncodeStatus failed.", e);
				return status;
			}
		}

		public void addLinks(String link) {
			links.add(link);
		}

		public int getCount() {
			return count;
		}

		public List<String> getLinks() {
			return links;
		}

		public String getStatus() {
			return status;
		}

		public void statics(Segment segment) {
			count += segment.getCount();
			if (links.size() < 60) {
				links.addAll(segment.getMessages());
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
		@Accessors(chain = false)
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

		public void statics(String status, Segment segment) {
			count += segment.getCount();
			StatusStatistics value = this.status.get(status);
			if (value == null) {
				value = new StatusStatistics(status);
				this.status.put(status, value);
			}
			value.statics(segment);
		}
	}
}
