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

@Accessors(chain = true, prefix = "m_")
public class DetailStatistics extends BaseVisitor {

	@Setter
	private String m_groupName;

	@Setter
	private String m_ip = "";

	@Setter
	private int m_minute;

	private Map<String, TypeStatistics> m_status = new TreeMap<String, TypeStatistics>();

	@Setter
	private String m_threadId;

	public Map<String, TypeStatistics> getStatus() {
		return m_status;
	}

	public String getSubTitle() {
		StringBuilder sb = new StringBuilder();
		if (StringUtils.isEmpty(m_threadId) && StringUtils.isEmpty(m_groupName)) {
			return "All Thread Groups";
		} else if (StringUtils.isNotEmpty(m_groupName) && StringUtils.isEmpty(m_threadId)) {
			return "All Threads in Group:" + m_groupName;
		} else if (StringUtils.isNotEmpty(m_groupName) && StringUtils.isNotEmpty(m_threadId)) {
			return "Thread :" + m_threadId;
		}
		return sb.toString();
	}

	public String getUrl() {
		StringBuilder sb = new StringBuilder();
		if (StringUtils.isNotEmpty(m_groupName)) {
			sb.append("&group=").append(m_groupName);
		}
		if (StringUtils.isNotEmpty(m_threadId)) {
			sb.append("&thread=").append(m_threadId);
		}
		return sb.toString();
	}

	private boolean isContents(String groupName, String threadId) {
		if (m_groupName != null && m_groupName.equals(groupName) == false) {
			return false;
		}
		if (m_threadId != null && m_threadId.equals(threadId) == false) {
			return false;
		}
		return true;
	}

	private void statisticsSegment(Segment segment, String type, String status) {
		TypeStatistics statusValue = m_status.get(type);

		if (statusValue == null) {
			statusValue = new TypeStatistics(type);
			m_status.put(type, statusValue);
		}
		statusValue.statics(status, segment);
	}

	@Override
	public void visitMachine(Machine machine) {
		if (machine.getIp().equals(m_ip)) {
			Collection<Entity> entities = machine.getEntities().values();

			for (Entity entity : entities) {
				Map<String, JavaThread> threads = entity.getThreads();

				for (JavaThread thread : threads.values()) {
					String threadId = thread.getId();
					String groupName = thread.getGroupName();

					if (isContents(groupName, threadId)) {
						Segment segment = thread.getSegments().get(m_minute);

						if (segment != null) {
							statisticsSegment(segment, entity.getType(), entity.getStatus());
						}
					}
				}
			}
		}
	}

	@Accessors(chain = true, prefix = "m_")
	public static class StatusStatistics {
		@Setter
		private int m_count;

		@Setter
		private List<String> m_links = new ArrayList<String>();

		@Setter
		private String m_status;

		private StatusStatistics(String status) {
			m_status = status;
		}

		public String getEncodeStatus() {
			try {
				return URLEncoder.encode(m_status, "utf-8");
			} catch (Exception e) {
				return m_status;
			}
		}

		public void addLinks(String link) {
			m_links.add(link);
		}

		public int getCount() {
			return m_count;
		}

		public List<String> getLinks() {
			return m_links;
		}

		public String getStatus() {
			return m_status;
		}

		public void statics(Segment segment) {
			m_count += segment.getCount();
			if (m_links.size() < 60) {
				m_links.addAll(segment.getMessages());
				if (m_links.size() > 60) {
					m_links = m_links.subList(0, 60);
				}
			}
		}
	}

	public static class TypeStatistics {
		@Setter
		@Accessors(chain = true, prefix = "m_")
		private int m_count;

		@Setter
		@Accessors(chain = false, prefix = "m_")
		private Map<String, StatusStatistics> m_status = new LinkedHashMap<String, StatusStatistics>();

		@Setter
		@Accessors(chain = true, prefix = "m_")
		private String m_type;

		public TypeStatistics(String type) {
			m_type = type;
		}

		public int getCount() {
			return m_count;
		}

		public Map<String, StatusStatistics> getStatus() {
			Map<String, StatusStatistics> result = SortHelper
									.sortMap(m_status,	new Comparator<java.util.Map.Entry<String, StatusStatistics>>() {
										@Override
										public int compare(java.util.Map.Entry<String, StatusStatistics> o1,
																java.util.Map.Entry<String, StatusStatistics> o2) {
											return o2.getValue().getCount() - o1.getValue().getCount();
										}
									});
			return result;
		}

		public String getType() {
			return m_type;
		}

		public void statics(String status, Segment segment) {
			m_count += segment.getCount();
			StatusStatistics value = m_status.get(status);
			if (value == null) {
				value = new StatusStatistics(status);
				m_status.put(status, value);
			}
			value.statics(segment);
		}
	}
}
