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
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.Range;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;

public class AllNameMerger extends BaseVisitor {

	public TransactionReport report;

	public String currentIp;

	public String currentType;

	public String currentName;

	public int currentRange;

	public int currentDuration;

	public TransactionReportMerger merger = new TransactionReportMerger(new TransactionReport());

	public TransactionReport getReport() {
		return report;
	}

	@Override
	public void visitDuration(Duration duration) {
		currentDuration = duration.getValue();
		Duration temp = report.findOrCreateMachine(currentIp).findOrCreateType(currentType)
								.findOrCreateName(currentName).findOrCreateDuration(currentDuration);

		merger.mergeDuration(temp, duration);

		Duration all = report.findOrCreateMachine(currentIp).findOrCreateType(currentType)
								.findOrCreateName(Constants.ALL).findOrCreateDuration(currentDuration);

		merger.mergeDuration(all, duration);

		super.visitDuration(duration);
	}

	@Override
	public void visitMachine(Machine machine) {
		currentIp = machine.getIp();
		report.findOrCreateMachine(currentIp);
		super.visitMachine(machine);
	}

	@Override
	public void visitName(TransactionName name) {
		currentName = name.getId();
		TransactionName temp = report.findOrCreateMachine(currentIp).findOrCreateType(currentType)
								.findOrCreateName(currentName);

		merger.mergeName(temp, name);

		TransactionName all = report.findOrCreateMachine(currentIp).findOrCreateType(currentType)
								.findOrCreateName(Constants.ALL);
		merger.mergeName(all, name);

		merger.mergeName(temp, name);
		super.visitName(name);
	}

	@Override
	public void visitRange(Range range) {
		currentRange = range.getValue();
		Range temp = report.findOrCreateMachine(currentIp).findOrCreateType(currentType).findOrCreateName(currentName)
								.findOrCreateRange(currentRange);

		merger.mergeRange(temp, range);

		Range all = report.findOrCreateMachine(currentIp).findOrCreateType(currentType).findOrCreateName(Constants.ALL)
								.findOrCreateRange(currentRange);

		merger.mergeRange(all, range);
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
		TransactionType temp = report.findOrCreateMachine(currentIp).findOrCreateType(currentType);

		merger.mergeType(temp, type);
		super.visitType(type);
	}

}
