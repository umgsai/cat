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
package com.dianping.cat.report.page.problem.task;

import java.util.Date;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.GraphTrendUtil;
import com.dianping.cat.consumer.problem.model.entity.Duration;
import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.GraphTrend;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.entity.ProblemReport;
import com.dianping.cat.consumer.problem.model.transform.BaseVisitor;
import com.dianping.cat.helper.TimeHelper;

public class ProblemReportDailyGraphCreator {

	private ProblemReport report;

	private int length;

	private int duration = 1;

	private Date start;

	public ProblemReportDailyGraphCreator(ProblemReport problemReport, int length, Date start) {
		report = problemReport;
		this.length = length;
		this.start = start;
	}

	public void createGraph(ProblemReport from) {
		new ProblemReportVisitor().visitProblemReport(from);
	}

	class ProblemReportVisitor extends BaseVisitor {

		private Machine currentMachine;

		private Entity currentEntity;

		private int day;

		private Long[] fails;

		@Override
		public void visitMachine(Machine machine) {
			String ip = machine.getIp();
			currentMachine = report.findOrCreateMachine(ip);
			super.visitMachine(machine);
		}

		@Override
		public void visitEntity(Entity entity) {
			entity.setGraphTrend(null);

			String id = entity.getId();
			currentEntity = currentMachine.findOrCreateEntity(id);

			GraphTrend graphTrend = currentEntity.getGraphTrend();

			if (graphTrend == null) {
				graphTrend = new GraphTrend();
				graphTrend.setDuration(duration);
				currentEntity.setGraphTrend(graphTrend);
			}
			fails = GraphTrendUtil.parseToLong(graphTrend.getFails(), length);

			super.visitEntity(entity);

			graphTrend.setFails(StringUtils.join(fails, GraphTrendUtil.GRAPH_SPLITTER));
		}

		@Override
		public void visitDuration(Duration duration) {
			fails[day] += duration.getCount();
		}

		@Override
		public void visitProblemReport(ProblemReport problemReport) {
			Date from = problemReport.getStartTime();
			day = (int) ((from.getTime() - start.getTime()) / TimeHelper.ONE_DAY);

			super.visitProblemReport(problemReport);
		}
	}
}
