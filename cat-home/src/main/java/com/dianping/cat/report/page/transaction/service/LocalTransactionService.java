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
package com.dianping.cat.report.page.transaction.service;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.transaction.TransactionAnalyzer;
import com.dianping.cat.consumer.transaction.TransactionReportMerger;
import com.dianping.cat.consumer.transaction.model.entity.*;
import com.dianping.cat.consumer.transaction.model.transform.DefaultSaxParser;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.mvc.ApiPayload;
import com.dianping.cat.report.ReportBucket;
import com.dianping.cat.report.ReportBucketManager;
import com.dianping.cat.report.service.LocalModelService;
import com.dianping.cat.report.service.ModelPeriod;
import com.dianping.cat.report.service.ModelRequest;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("localTransactionService")
public class LocalTransactionService extends LocalModelService<TransactionReport> {

	public static final String ID = TransactionAnalyzer.ID;

	@Resource(name = "reportBucketManager")
	private ReportBucketManager reportBucketManager;

	public LocalTransactionService() {
		super(TransactionAnalyzer.ID);
	}

	@Override
	public String buildReport(ModelRequest request, ModelPeriod period, String domain, ApiPayload payload)
							throws Exception {
		List<TransactionReport> reports = super.getReport(period, domain);
		TransactionReport report = null;

		if (reports != null) {
			report = new TransactionReport(domain);
			TransactionReportMerger merger = new TransactionReportMerger(report);

			for (TransactionReport tmp : reports) {
				tmp.accept(merger);
			}
		}

		if ((report == null || report.getIps().isEmpty()) && period.isLast()) {
			long startTime = request.getStartTime();
			report = getReportFromLocalDisk(startTime, domain);
		}
		if (report == null) {
			report = new TransactionReport(domain);
			report.setStartTime(new Date(request.getStartTime()));
			report.setEndTime(new Date(request.getStartTime() + TimeHelper.ONE_HOUR - 1));
		}
		return filterReport(payload, report);
	}

	private String filterReport(ApiPayload payload, TransactionReport report) {
		String type = payload.getType();
		String name = payload.getName();
		String ip = payload.getIpAddress();
		int min = payload.getMin();
		int max = payload.getMax();
		String xml;

		try {
			TransactionReportFilter filter = new TransactionReportFilter(type, name, ip, min, max);

			xml = filter.buildXml(report);
		} catch (Exception e) {
			log.warn("LocalTransactionService.filterReport failed.", e);
			TransactionReportFilter filter = new TransactionReportFilter(type, name, ip, min, max);

			xml = filter.buildXml(report);
		}
		return xml;
	}

	private TransactionReport getReportFromLocalDisk(long timestamp, String domain) throws Exception {
		TransactionReport report = new TransactionReport(domain);
		TransactionReportMerger merger = new TransactionReportMerger(report);
		ReportBucketManager bucketManager = getBucketManager();

		report.setStartTime(new Date(timestamp));
		report.setEndTime(new Date(timestamp + TimeHelper.ONE_HOUR - 1));

		if (bucketManager == null) {
			return report;
		}
		for (int i = 0; i < getAnalyzerCount(); i++) {
			ReportBucket bucket = null;
			try {
				bucket = bucketManager.getReportBucket(timestamp, TransactionAnalyzer.ID, i);
				String xml = bucket.findById(domain);

				if (xml != null) {
					TransactionReport tmp = DefaultSaxParser.parse(xml);

					tmp.accept(merger);
				}
			} finally {
				if (bucket != null) {
					bucketManager.closeBucket(bucket);
				}
			}
		}
		return report;
	}

	private ReportBucketManager getBucketManager() {
		return reportBucketManager;
	}

	public void setBucketManager(ReportBucketManager bucketManager) {
		reportBucketManager = bucketManager;
	}

	public static class TransactionReportFilter
							extends	com.dianping.cat.consumer.transaction.model.transform.DefaultXmlBuilder {
		private String ipAddress;

		private String name;

		private String type;

		private int min;

		private int max;

		public TransactionReportFilter(String type, String name, String ip, int min, int max) {
			super(true, new StringBuilder(DEFAULT_SIZE));
			this.type = type;
			this.name = name;
			ipAddress = ip;
			this.min = min;
			this.max = max;
		}

		@Override
		public void visitAllDuration(AllDuration duration) {
		}

		@Override
		public void visitDuration(Duration duration) {
			if (type != null && name != null) {
				super.visitDuration(duration);
			}
		}

		@Override
		public void visitMachine(com.dianping.cat.consumer.transaction.model.entity.Machine machine) {
			if (ipAddress == null || ipAddress.equals(Constants.ALL)) {
				super.visitMachine(machine);
			} else if (machine.getIp().equals(ipAddress)) {
				super.visitMachine(machine);
			}
		}

		@Override
		public void visitName(TransactionName name) {
			if (type != null) {
				visitTransactionName(name);
			}
		}

		@Override
		public void visitRange(Range range) {
			if (type != null && name != null) {
				int minute = range.getValue();

				if (min == -1 && max == -1) {
					super.visitRange(range);
				} else if (minute <= max && minute >= min) {
					super.visitRange(range);
				}
			}
		}

		private void visitTransactionName(TransactionName name) {
			super.visitName(name);
		}

		@Override
		public void visitTransactionReport(TransactionReport transactionReport) {
			synchronized (transactionReport) {
				super.visitTransactionReport(transactionReport);
			}
		}

		@Override
		public void visitType(TransactionType type) {
			if (this.type == null) {
				super.visitType(type);
			} else if (type.getId().equals(this.type)) {
				super.visitType(type);
			}
		}

	}

}
