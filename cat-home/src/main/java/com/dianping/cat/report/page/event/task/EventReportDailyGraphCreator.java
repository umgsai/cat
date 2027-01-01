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

import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.GraphTrendUtil;
import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.event.model.entity.GraphTrend;
import com.dianping.cat.consumer.event.model.entity.Machine;
import com.dianping.cat.consumer.event.model.transform.BaseVisitor;
import com.dianping.cat.helper.TimeHelper;

public class EventReportDailyGraphCreator {

	private EventReport report;

	private int length;

	private int duration = 1;

	private Date start;

	public EventReportDailyGraphCreator(EventReport eventReport, int length, Date start) {
		report = eventReport;
		this.length = length;
		this.start = start;
	}

	public void createGraph(EventReport from) {
		new EventReportVisitor().visitEventReport(from);
	}

	class EventReportVisitor extends BaseVisitor {

		private Machine currentMachine;

		private EventType currentType;

		private EventName currentName;

		private int day;

		private void buildGraphTrend(GraphTrend graph, long totalCount, long failCount) {
			Long[] count = GraphTrendUtil.parseToLong(graph.getCount(), length);
			Long[] fails = GraphTrendUtil.parseToLong(graph.getFails(), length);

			count[day] = totalCount;
			fails[day] = failCount;

			graph.setCount(StringUtils.join(count, GraphTrendUtil.GRAPH_SPLITTER));
			graph.setFails(StringUtils.join(fails, GraphTrendUtil.GRAPH_SPLITTER));
		}

		@Override
		public void visitMachine(Machine machine) {
			String ip = machine.getIp();
			currentMachine = report.findOrCreateMachine(ip);
			super.visitMachine(machine);
		}

		@Override
		public void visitName(EventName name) {
			name.setGraphTrend(null);

			String nameId = name.getId();
			currentName = currentType.findOrCreateName(nameId);

			GraphTrend graph = currentName.getGraphTrend();

			if (graph == null) {
				graph = new GraphTrend();
				graph.setDuration(duration);
				currentName.setGraphTrend(graph);
			}
			buildGraphTrend(graph, name.getTotalCount(), name.getFailCount());

			super.visitName(name);
		}

		@Override
		public void visitEventReport(EventReport transactionReport) {
			Date from = transactionReport.getStartTime();

			day = (int) ((from.getTime() - start.getTime()) / TimeHelper.ONE_DAY);
			super.visitEventReport(transactionReport);
		}

		@Override
		public void visitType(EventType type) {
			type.setGraphTrend(null);

			String typeId = type.getId();
			currentType = currentMachine.findOrCreateType(typeId);

			GraphTrend graph = currentType.getGraphTrend();

			if (graph == null) {
				graph = new GraphTrend();
				graph.setDuration(duration);
				currentType.setGraphTrend(graph);
			}
			buildGraphTrend(graph, type.getTotalCount(), type.getFailCount());

			super.visitType(type);
		}
	}

}
