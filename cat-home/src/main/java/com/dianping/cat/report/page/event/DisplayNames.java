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

import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DisplayNames {

	private List<EventNameModel> results = new ArrayList<EventNameModel>();

	public DisplayNames display(String sorted, String type, String ip, EventReport report) {
		Map<String, EventType> types = report.findOrCreateMachine(ip).getTypes();
		EventName all = new EventName("TOTAL");
		all.setTotalPercent(1);
		if (types != null) {
			EventType names = types.get(type);

			if (names != null) {
				for (Entry<String, EventName> entry : names.getNames().entrySet()) {
					results.add(new EventNameModel(entry.getKey(), entry.getValue()));
					mergeName(all, entry.getValue());
				}
			}
		}
		if (sorted == null) {
			sorted = "avg";
		}
		Collections.sort(results, new EventComparator(sorted));

		long total = all.getTotalCount();
		for (EventNameModel nameModel : results) {
			EventName eventName = nameModel.getDetail();
			eventName.setTotalPercent(eventName.getTotalCount() / (double) total);
		}
		results.add(0, new EventNameModel("TOTAL", all));
		return this;
	}

	public List<EventNameModel> getResults() {
		return results;
	}

	public void mergeName(EventName old, EventName other) {
		old.setTotalCount(old.getTotalCount() + other.getTotalCount());
		old.setFailCount(old.getFailCount() + other.getFailCount());

		if (old.getTotalCount() > 0) {
			old.setFailPercent(old.getFailCount() * 100.0 / old.getTotalCount());
		}

		if (old.getSuccessMessageUrl() == null) {
			old.setSuccessMessageUrl(other.getSuccessMessageUrl());
		}

		if (old.getFailMessageUrl() == null) {
			old.setFailMessageUrl(other.getFailMessageUrl());
		}
	}

	public static class EventComparator implements Comparator<EventNameModel> {

		private String sorted;

		public EventComparator(String type) {
			sorted = type;
		}

		@Override
		public int compare(EventNameModel m1, EventNameModel m2) {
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

	public static class EventNameModel {
		private EventName detail;

		private String type;

		public EventNameModel(String str, EventName detail) {
			type = str;
			this.detail = detail;
		}

		public EventName getDetail() {
			return detail;
		}

		public String getName() {
			String id = detail.getId();

			try {
				return URLEncoder.encode(id, "utf-8");
			} catch (Exception e) {
				log.warn("EventNameModel.getName failed.", e);
				return id;
			}
		}

		public String getType() {
			return type;
		}
	}

}
