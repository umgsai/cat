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
package com.dianping.cat.report.page.dependency;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import com.dianping.cat.consumer.top.model.entity.Domain;
import com.dianping.cat.consumer.top.model.entity.Error;
import com.dianping.cat.consumer.top.model.entity.Segment;
import com.dianping.cat.consumer.top.model.entity.TopReport;
import com.dianping.cat.consumer.top.model.transform.BaseVisitor;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.home.exception.entity.ExceptionLimit;
import com.dianping.cat.report.alert.exception.ExceptionRuleConfigManager;

import lombok.Setter;
import lombok.experimental.Accessors;

public class TopMetric extends BaseVisitor {

	private transient ExceptionRuleConfigManager configManager;

	private transient List<String> excludedDomains;

	private transient String currentDomain;

	private transient Date currentStart;

	private transient SimpleDateFormat dateFormat = new SimpleDateFormat("HH:mm");

	@Setter
	private MetricItem error;

	private transient long currentTime = System.currentTimeMillis();

	private Integer currentMinute;

	@Setter
	@Accessors(chain = true)
	private Date end;

	@Setter
	@Accessors(chain = true)
	private Date start;

	public TopMetric(int count, int tops, ExceptionRuleConfigManager configManager) {
		this.configManager = configManager;
		error = new MetricItem(count, tops);
	}

	public TopMetric(int count, int tops, ExceptionRuleConfigManager configManager, List<String> excludedDomains) {
		this(count, tops, configManager);
		this.excludedDomains = excludedDomains;
	}

	public MetricItem getError() {
		return error;
	}

	@Override
	public void visitDomain(Domain domain) {
		currentDomain = domain.getName();

		if (excludedDomains == null || !excludedDomains.contains(currentDomain)) {
			super.visitDomain(domain);
		}
	}

	@Override
	public void visitError(Error error) {
		String exception = error.getId();
		long count = error.getCount();
		Date minute = new Date(currentStart.getTime() + currentMinute * TimeHelper.ONE_MINUTE);
		String minuteStr = dateFormat.format(minute);

		this.error.addError(minuteStr, currentDomain, exception, count);
		super.visitError(error);
	}

	@Override
	public void visitSegment(Segment segment) {
		currentMinute = segment.getId();
		long time = currentStart.getTime() + currentMinute * TimeHelper.ONE_MINUTE;

		if (start != null && end != null) {
			if (time > end.getTime() || time < start.getTime()) {
				return;
			}
		}
		if (time <= currentTime + TimeHelper.ONE_MINUTE) {
			Date minute = new Date(currentStart.getTime() + currentMinute * TimeHelper.ONE_MINUTE);
			String minuteStr = dateFormat.format(minute);

			error.addIndex(minuteStr, currentDomain, segment.getError());
			super.visitSegment(segment);
		}
	}

	@Override
	public void visitTopReport(TopReport topReport) {
		currentStart = topReport.getStartTime();
		super.visitTopReport(topReport);

		error.buildDisplayResult();
	}

	public static class ItemCompartor implements Comparator<Item> {

		@Override
		public int compare(Item o1, Item o2) {
			int alert = 0;

			if (o2.getAlert() > o1.getAlert()) {
				alert = 1;
			} else if (o2.getAlert() < o1.getAlert()) {
				alert = -1;
			}
			int value = Double.compare(o2.getValue(), o1.getValue());

			return alert == 0 ? value : alert;
		}
	}

	public static class StringCompartor implements Comparator<String> {

		@Override
		public int compare(String o1, String o2) {
			String hour1 = o1.substring(0, 2);
			String hour2 = o2.substring(0, 2);

			if (!hour1.equals(hour2)) {
				int hour1Value = Integer.parseInt(hour1);
				int hour2Value = Integer.parseInt(hour2);

				if (hour1Value == 0 && hour2Value == 23) {
					return -1;
				} else if (hour1Value == 23 && hour2Value == 0) {
					return 1;
				} else {
					return hour2Value - hour1Value;
				}
			} else {
				String first = o1.substring(3, 5);
				String end = o2.substring(3, 5);

				return Integer.parseInt(end) - Integer.parseInt(first);
			}
		}
	}

	public class Item {

		private static final String ERROR_COLOR = "red";

		private static final String WARN_COLOR = "#bfa22f";

		@Setter
		private String domain;

		private double value;

		private int alert;

		@Setter
		private Map<String, Double> exceptions = new HashMap<String, Double>();

		public Item(String domain, double value) {
			this.domain = domain;
			this.value = value;
		}

		private String buildErrorText(String str, String color) {
			StringBuilder sb = new StringBuilder();
			sb.append("<span style='color:" + color + "'>").append("<strong>");
			sb.append(str).append("</strong>").append("</span>");

			return sb.toString();
		}

		public int getAlert() {
			return alert;
		}

		public String getDomain() {
			return domain;
		}

		public String getErrorInfo() {
			StringBuilder sb = new StringBuilder();

			for (Entry<String, Double> entry : exceptions.entrySet()) {

				double value = entry.getValue().doubleValue();
				double warnLimit = -1;
				double errorLimit = -1;

				if (configManager != null) {
					ExceptionLimit exceptionLimit = configManager.queryExceptionLimit(domain, entry.getKey());
					if (exceptionLimit != null) {
						warnLimit = exceptionLimit.getWarning();
						errorLimit = exceptionLimit.getError();
					}
				}
				if (errorLimit > 0 && value >= errorLimit) {
					sb.append(buildErrorText(entry.getKey() + " " + value, ERROR_COLOR)).append("<br/>");
				} else if (warnLimit > 0 && value >= warnLimit) {
					sb.append(buildErrorText(entry.getKey() + " " + value, WARN_COLOR)).append("<br/>");
				} else {
					sb.append(entry.getKey()).append(" ");
					sb.append(value).append("<br/>");
				}
			}
			return sb.toString();
		}

		public Map<String, Double> getException() {
			return exceptions;
		}

		public double getValue() {
			return value;
		}

		public void setValue(double value) {
			this.value = value;
			double warningLimit = -1;
			double errorLimit = -1;

			if (configManager != null) {
				ExceptionLimit totalLimit = configManager.queryTotalLimitByDomain(domain);

				if (totalLimit != null) {
					warningLimit = totalLimit.getWarning();
					errorLimit = totalLimit.getError();
				}
			}
			if (errorLimit > 0 && value > errorLimit) {
				alert = 2;
			} else if (warningLimit > 0 && value > warningLimit) {
				alert = 1;
			}
		}

	}

	public class MetricItem {
		private int minuteCount;

		private int itemSize;

		private transient Map<String, Map<String, Item>> items = new LinkedHashMap<String, Map<String, Item>>();

		private Map<String, List<Item>> result;

		public MetricItem(int minuteCount, int itemSize) {
			this.minuteCount = minuteCount;
			this.itemSize = itemSize;
		}

		public void addError(String minute, String domain, String exception, long count) {
			Item item = findOrCreateItem(minute, domain);
			Double d = item.getException().get(exception);

			if (d == null) {
				d = Double.valueOf(count);
			} else {
				d = d + count;
			}
			item.getException().put(exception, d);
		}

		public void addIndex(String minute, String domain, double value) {
			Item item = findOrCreateItem(minute, domain);
			item.setValue(item.getValue() + value);
		}

		public void buildDisplayResult() {
			Map<String, List<Item>> temp = new LinkedHashMap<String, List<Item>>();
			List<String> keyList = new ArrayList<String>(items.keySet());
			Collections.sort(keyList, new StringCompartor());

			if (keyList.size() > minuteCount) {
				keyList = keyList.subList(0, minuteCount);
			}

			for (String key : keyList) {
				List<Item> valule = new ArrayList<Item>(items.get(key).values());

				Collections.sort(valule, new ItemCompartor());

				if (valule.size() > itemSize) {
					valule = valule.subList(0, itemSize);
				}

				if (keyList.contains(key)) {
					temp.put(key, valule);
				}
			}
			result = temp;
		}

		private Item findOrCreateItem(String minute, String domain) {
			Map<String, Item> temp = items.get(minute);

			if (temp == null) {
				temp = new LinkedHashMap<String, Item>();
				items.put(minute, temp);
			}
			Item item = temp.get(domain);

			if (item == null) {
				item = new Item(domain, 0);
				temp.put(domain, item);
			}

			return item;
		}

		public Map<String, List<Item>> getResult() {
			return result;
		}
	}
}
