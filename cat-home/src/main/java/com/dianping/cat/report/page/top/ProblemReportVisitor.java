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
package com.dianping.cat.report.page.top;

import java.text.SimpleDateFormat;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.entity.ProblemReport;
import com.dianping.cat.consumer.problem.model.entity.Segment;
import com.dianping.cat.consumer.problem.model.transform.BaseVisitor;
import com.dianping.cat.report.page.top.DomainInfo.Metric;

public class ProblemReportVisitor extends BaseVisitor {

	private DomainInfo info;

	private String ipAddress;

	private String type;

	private String date;

	private Integer minute;

	public ProblemReportVisitor(String ipAddress, DomainInfo info, String type) {
		this.info = info;
		this.type = type;
		this.ipAddress = ipAddress;
	}

	@Override
	public void visitProblemReport(ProblemReport problemReport) {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:");

		date = sdf.format(problemReport.getStartTime());
		super.visitProblemReport(problemReport);
	}

	@Override
	public void visitMachine(Machine machine) {
		String id = machine.getIp();

		if (Constants.ALL.equals(ipAddress) || id.equals(ipAddress)) {
			super.visitMachine(machine);
		}
	}

	@Override
	public void visitEntity(Entity entity) {
		if (type.equals(entity.getType())) {
			super.visitEntity(entity);
		}
	}

	@Override
	public void visitSegment(Segment segment) {
		minute = segment.getId();
		int count = segment.getCount();
		String key = "";

		if (minute >= 10) {
			key = date + minute;
		} else {
			key = date + '0' + minute;
		}
		Metric metric = info.getMetric(key);

		metric.addException(count);
	}

}