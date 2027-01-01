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
package com.dianping.cat.report.page.transaction.transform;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.transaction.TransactionReportMerger;
import com.dianping.cat.consumer.transaction.model.entity.Duration;
import com.dianping.cat.consumer.transaction.model.entity.Graph;
import com.dianping.cat.consumer.transaction.model.entity.Graph2;
import com.dianping.cat.consumer.transaction.model.entity.GraphTrend;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.Range;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;

public class AllMachineMerger extends BaseVisitor {

	public TransactionReport report;

	public String currentType;

	public String currentName = null;

	public Integer currentRange;

	public Integer currentDuration;

	public TransactionReportMerger merger = new TransactionReportMerger(new TransactionReport());

	public TransactionReport getReport() {
		return report;
	}

	@Override
	public void visitDuration(Duration duration) {
		currentDuration = duration.getValue();
		Duration temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
								.findOrCreateName(currentName).findOrCreateDuration(currentDuration);

		merger.mergeDuration(temp, duration);

		super.visitDuration(duration);
	}

	@Override
	public void visitMachine(Machine machine) {
		report.findOrCreateMachine(Constants.ALL);
		super.visitMachine(machine);
	}

	@Override
	public void visitName(TransactionName name) {
		currentName = name.getId();
		TransactionName temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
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
	public void visitTransactionReport(TransactionReport transactionReport) {
		report = new TransactionReport(transactionReport.getDomain());
		report.setStartTime(transactionReport.getStartTime());
		report.setEndTime(transactionReport.getEndTime());
		report.getIps().addAll(transactionReport.getIps());

		super.visitTransactionReport(transactionReport);
	}

	@Override
	public void visitType(TransactionType type) {
		currentType = type.getId();
		TransactionType temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType);

		merger.mergeType(temp, type);
		super.visitType(type);
	}

	@Override
	public void visitGraph(Graph graph) {
		int duration = graph.getDuration();
		Graph temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
								.findOrCreateName(currentName).findOrCreateGraph(duration);

		merger.mergeGraph(temp, graph);
		super.visitGraph(graph);
	}

	@Override
	public void visitGraph2(Graph2 graph2) {
		int duration = graph2.getDuration();
		Graph2 temp = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
								.findOrCreateGraph2(duration);

		merger.mergeGraph2(temp, graph2);
		super.visitGraph2(graph2);
	}

	@Override
	public void visitGraphTrend(GraphTrend graph) {
		GraphTrend temp = null;

		if (currentName != null) {
			TransactionName name = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType)
									.findOrCreateName(currentName);
			temp = name.getGraphTrend();

			if (temp == null) {
				temp = new GraphTrend();
				temp.setDuration(graph.getDuration());
				name.setGraphTrend(temp);
			}
		} else {
			TransactionType type = report.findOrCreateMachine(Constants.ALL).findOrCreateType(currentType);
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
