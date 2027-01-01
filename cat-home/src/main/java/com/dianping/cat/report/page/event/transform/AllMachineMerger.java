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
package com.dianping.cat.report.page.event.transform;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.event.EventReportMerger;
import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.event.model.entity.GraphTrend;
import com.dianping.cat.consumer.event.model.entity.Machine;
import com.dianping.cat.consumer.event.model.entity.Range;
import com.dianping.cat.consumer.event.model.transform.BaseVisitor;

public class AllMachineMerger extends BaseVisitor {

	public EventReport report;

	public String currentType = null;

	public String currentName = null;

	public Integer currentRange;

	public EventReportMerger merger = new EventReportMerger(new EventReport());

	public EventReport getReport() {
		return report;
	}

	@Override
	public void visitEventReport(EventReport eventReport) {
		report = new EventReport(eventReport.getDomain());
		report.setStartTime(eventReport.getStartTime());
		report.setEndTime(eventReport.getEndTime());
		report.getIps().addAll(eventReport.getIps());

		super.visitEventReport(eventReport);
	}

	@Override
	public void visitMachine(Machine machine) {
		report.findOrCreateMachine(Constants.ALL);
		super.visitMachine(machine);
	}

	@Override
	public void visitName(EventName name) {
		currentName = name.getId();
		EventName temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
								.findOrCreateName(currentName);

		merger.mergeName(temp, name);
		super.visitName(name);
		currentName = null;
	}

	@Override
	public void visitRange(Range range) {
		currentRange = range.getValue();
		Range temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
								.findOrCreateName(currentName).findOrCreateRange(currentRange);

		merger.mergeRange(temp, range);
		super.visitRange(range);
	}

	@Override
	public void visitType(EventType type) {
		currentType = type.getId();
		EventType temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType);

		merger.mergeType(temp, type);
		super.visitType(type);
		currentType = null;
	}

	@Override
	public void visitGraphTrend(GraphTrend graph) {
		GraphTrend temp = null;

		if (currentName != null) {
			EventName name = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
									.findOrCreateName(currentName);
			temp = name.getGraphTrend();

			if (temp == null) {
				temp = new GraphTrend();
				temp.setDuration(graph.getDuration());
				name.setGraphTrend(temp);
			}
		} else {
			EventType type = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType);
			temp = type.getGraphTrend();

			if (temp == null) {
				temp = new GraphTrend();
				temp.setDuration(graph.getDuration());
				type.setGraphTrend(temp);
			}
		}

		merger.mergeGraphTrend(temp, graph);
		super.visitGraphTrend(graph);
	}
}
