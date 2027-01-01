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
package com.dianping.cat.report.page.event.task;

import java.util.Calendar;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.GraphTrendUtil;
import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.event.model.entity.GraphTrend;
import com.dianping.cat.consumer.event.model.entity.Machine;
import com.dianping.cat.consumer.event.model.entity.Range;
import com.dianping.cat.consumer.event.model.transform.BaseVisitor;

public class EventReportHourlyGraphCreator {

	public static final int DEFAULT_DURATION = 10;

	private EventReport report;

	private int duration;

	public EventReportHourlyGraphCreator(EventReport eventReport, int duration) {
		report = eventReport;

		if (duration > 0 && (60 % duration == 0)) {
			this.duration = duration;
		} else {
			this.duration = DEFAULT_DURATION;
		}
	}

	public void createGraph(EventReport from) {
		new EventReportVisitor().visitEventReport(from);
	}

	class EventReportVisitor extends BaseVisitor {

		private Machine currentMachine;

		private EventType currentType;

		private EventName currentName;

		private Integer[] currentNameCount = new Integer[60];

		private Integer[] currentNameFails = new Integer[60];

		private Integer[] currentTypeCount = new Integer[60];

		private Integer[] currentTypeFails = new Integer[60];

		private int currentHour;

		private int graphLength;

		private void buildGraphTrend(GraphTrend graph, boolean isType) {
			Long[] count = GraphTrendUtil.parseToLong(graph.getCount(), graphLength);
			Long[] fails = GraphTrendUtil.parseToLong(graph.getFails(), graphLength);

			long countValue = 0;
			long failsValue = 0;

			for (int i = 0; i < 60; i++) {
				countValue += isType ? currentTypeCount[i] : currentNameCount[i];
				failsValue += isType ? currentTypeFails[i] : currentNameFails[i];

				if ((i + 1) % duration == 0) {
					int index = currentHour * (60 / duration) + (i + 1) / duration - 1;
					count[index] = (long) Math.ceil((countValue + 0.0) / duration);
					fails[index] = (long) Math.ceil((failsValue + 0.0) / duration);

					countValue = 0;
					failsValue = 0;
				}
			}

			graph.setCount(StringUtils.join(count, GraphTrendUtil.GRAPH_SPLITTER));
			graph.setFails(StringUtils.join(fails, GraphTrendUtil.GRAPH_SPLITTER));
		}

		private void initNameParams() {
			for (int i = 0; i < 60; i++) {
				currentNameCount[i] = 0;
				currentNameFails[i] = 0;
			}
		}

		private void initTypeParams() {
			for (int i = 0; i < 60; i++) {
				currentTypeCount[i] = 0;
				currentTypeFails[i] = 0;
			}
		}

		@Override
		public void visitMachine(Machine machine) {
			String ip = machine.getIp();
			currentMachine = report.findOrCreateMachine(ip);
			super.visitMachine(machine);
		}

		@Override
		public void visitName(EventName name) {
			String nameId = name.getId();
			currentName = currentType.findOrCreateName(nameId);

			initNameParams();
			super.visitName(name);

			GraphTrend graphTrend = currentName.getGraphTrend();

			if (graphTrend == null) {
				graphTrend = new GraphTrend();
				graphTrend.setDuration(duration);
				currentName.setGraphTrend(graphTrend);
			}
			buildGraphTrend(graphTrend, false);
		}

		@Override
		public void visitRange(Range range) {
			int index = range.getValue();
			currentNameCount[index] = range.getCount();
			currentNameFails[index] = range.getFails();
			currentTypeCount[index] += range.getCount();
			currentTypeFails[index] += range.getFails();
		}

		@Override
		public void visitEventReport(EventReport eventReport) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(eventReport.getStartTime());

			currentHour = cal.get(Calendar.HOUR_OF_DAY);
			graphLength = (60 / duration) * 24;
			super.visitEventReport(eventReport);
		}

		@Override
		public void visitType(EventType type) {
			String typeId = type.getId();
			currentType = currentMachine.findOrCreateType(typeId);

			initTypeParams();
			super.visitType(type);

			GraphTrend graphTrend = currentType.getGraphTrend();

			if (graphTrend == null) {
				graphTrend = new GraphTrend();
				graphTrend.setDuration(duration);
				currentType.setGraphTrend(graphTrend);
			}
			buildGraphTrend(graphTrend, true);
		}
	}
}
