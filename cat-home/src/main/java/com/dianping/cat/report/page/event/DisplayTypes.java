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
package com.dianping.cat.report.page.event;

import java.net.URLEncoder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.event.model.entity.Machine;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DisplayTypes {

	private List<EventTypeModel> results = new ArrayList<EventTypeModel>();

	public DisplayTypes display(String sorted, String ip, EventReport report) {
		if (report == null) {
			return this;
		}
		Machine machine = report.getMachines().get(ip);
		if (machine == null) {
			return this;
		}
		Map<String, EventType> types = machine.getTypes();
		if (types != null) {
			for (Entry<String, EventType> entry : types.entrySet()) {
				results.add(new EventTypeModel(entry.getKey(), entry.getValue()));
			}
		}
		if (StringUtils.isNotEmpty(sorted)) {
			Collections.sort(results, new EventComparator(sorted));
		}
		return this;
	}

	public List<EventTypeModel> getResults() {
		return results;
	}

	public static class EventComparator implements Comparator<EventTypeModel> {

		private String sorted;

		public EventComparator(String type) {
			sorted = type;
		}

		@Override
		public int compare(EventTypeModel m1, EventTypeModel m2) {
			if (sorted.equals("name") || sorted.equals("type")) {
				return m1.getType().compareTo(m2.getType());
			}
			if (sorted.equals("total")) {
				return (int) (m2.getDetail().getTotalCount() - m1.getDetail().getTotalCount());
			}
			if (sorted.equals("failure")) {
				return (int) (m2.getDetail().getFailCount() - m1.getDetail().getFailCount());
			}
			if (sorted.equals("failurePercent")) {
				return (int) (m2.getDetail().getFailPercent() * 100 - m1.getDetail().getFailPercent() * 100);
			}
			return 0;
		}
	}

	public static class EventTypeModel {
		private EventType detail;

		private String type;

		public EventTypeModel(String str, EventType detail) {
			type = str;
			this.detail = detail;
		}

		public EventType getDetail() {
			return detail;
		}

		public String getType() {
			try {
				return URLEncoder.encode(type, "utf-8");
			} catch (Exception e) {
				log.warn("EventTypeModel.getType failed.", e);
				return type;
			}
		}
	}
}
