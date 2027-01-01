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
package com.dianping.cat.report.page.transaction.task;

import java.util.Calendar;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.GraphTrendUtil;
import com.dianping.cat.consumer.transaction.model.entity.GraphTrend;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.Range;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;

public class TransactionReportHourlyGraphCreator {

	public static final int DEFAULT_DURATION = 10;

	private TransactionReport report;

	private int duration;

	public TransactionReportHourlyGraphCreator(TransactionReport transactionReport, int duration) {
		report = transactionReport;

		if (duration > 0 && (60 % duration == 0)) {
			this.duration = duration;
		} else {
			this.duration = DEFAULT_DURATION;
		}
	}

	public void createGraph(TransactionReport from) {
		new TransactionReportVisitor().visitTransactionReport(from);
	}

	class TransactionReportVisitor extends BaseVisitor {

		private Machine currentMachine;

		private TransactionType currentType;

		private TransactionName currentName;

		private Integer[] currentNameCount = new Integer[60];

		private Integer[] currentNameFails = new Integer[60];

		private Double[] currentNameSum = new Double[60];

		private Integer[] currentTypeCount = new Integer[60];

		private Integer[] currentTypeFails = new Integer[60];

		private Double[] currentTypeSum = new Double[60];

		private int currentHour;

		private int graphLength;

		private void buildGraphTrend(GraphTrend graph, boolean isType) {
			Long[] count = GraphTrendUtil.parseToLong(graph.getCount(), graphLength);
			Long[] fails = GraphTrendUtil.parseToLong(graph.getFails(), graphLength);
			Double[] sum = GraphTrendUtil.parseToDouble(graph.getSum(), graphLength);
			Double[] avg = GraphTrendUtil.parseToDouble(graph.getAvg(), graphLength);

			long countValue = 0;
			double sumValue = 0;
			long failsValue = 0;
			double avgValue = 0;

			for (int i = 0; i < 60; i++) {
				countValue += isType ? currentTypeCount[i] : currentNameCount[i];
				sumValue += isType ? currentTypeSum[i] : currentNameSum[i];
				failsValue += isType ? currentTypeFails[i] : currentNameFails[i];

				if ((i + 1) % duration == 0) {
					if (countValue > 0) {
						avgValue = sumValue / countValue;
					}

					int index = currentHour * (60 / duration) + (i + 1) / duration - 1;
					count[index] = (long) Math.ceil((countValue + 0.0) / duration);
					fails[index] = (long) Math.ceil((failsValue + 0.0) / duration);
					sum[index] = sumValue / duration;
					avg[index] = avgValue;

					countValue = 0;
					sumValue = 0;
					avgValue = 0;
					failsValue = 0;
				}
			}

			graph.setCount(StringUtils.join(count, GraphTrendUtil.GRAPH_SPLITTER));
			graph.setAvg(StringUtils.join(avg, GraphTrendUtil.GRAPH_SPLITTER));
			graph.setSum(StringUtils.join(sum, GraphTrendUtil.GRAPH_SPLITTER));
			graph.setFails(StringUtils.join(fails, GraphTrendUtil.GRAPH_SPLITTER));
		}

		private void initNameParams() {
			for (int i = 0; i < 60; i++) {
				currentNameCount[i] = 0;
				currentNameFails[i] = 0;
				currentNameSum[i] = 0.0;
			}
		}

		private void initTypeParams() {
			for (int i = 0; i < 60; i++) {
				currentTypeCount[i] = 0;
				currentTypeFails[i] = 0;
				currentTypeSum[i] = 0.0;
			}
		}

		@Override
		public void visitMachine(Machine machine) {
			String ip = machine.getIp();
			currentMachine = report.findOrCreateMachine(ip);
			super.visitMachine(machine);
		}

		@Override
		public void visitName(TransactionName name) {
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
			currentNameSum[index] = range.getSum();
			currentNameFails[index] = range.getFails();
			currentTypeCount[index] += range.getCount();
			currentTypeSum[index] += range.getSum();
			currentTypeFails[index] += range.getFails();
		}

		@Override
		public void visitTransactionReport(TransactionReport transactionReport) {
			Calendar cal = Calendar.getInstance();
			cal.setTime(transactionReport.getStartTime());

			currentHour = cal.get(Calendar.HOUR_OF_DAY);
			graphLength = (60 / duration) * 24;
			super.visitTransactionReport(transactionReport);
		}

		@Override
		public void visitType(TransactionType type) {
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
