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
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.Range;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;
import com.dianping.cat.report.page.top.DomainInfo.Metric;

public class TransactionReportVisitor extends BaseVisitor {

	private DomainInfo info;

	private String ipAddress;

	private String type;

	private String date;

	public TransactionReportVisitor(String ipAddress, DomainInfo info, String type) {
		this.info = info;
		this.type = type;
		this.ipAddress = ipAddress;
	}

	@Override
	public void visitTransactionReport(TransactionReport transactionReport) {
		SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:");

		date = sdf.format(transactionReport.getStartTime());
		super.visitTransactionReport(transactionReport);
	}

	@Override
	public void visitMachine(Machine machine) {
		String id = machine.getIp();

		if (Constants.ALL.equals(ipAddress) || id.equals(ipAddress)) {
			super.visitMachine(machine);
		}
	}

	@Override
	public void visitType(TransactionType type) {
		if (type.getId().equals(this.type)) {
			super.visitType(type);
		}
	}

	@Override
	public void visitRange(Range range) {
		int minute = range.getValue();
		String key = "";

		if (minute >= 10) {
			key = date + minute;
		} else {
			key = date + '0' + minute;
		}
		Metric metric = info.getMetric(key);

		metric.get(type).setFail(range.getFails()).setValue(range.getCount(), range.getSum());
	}
}