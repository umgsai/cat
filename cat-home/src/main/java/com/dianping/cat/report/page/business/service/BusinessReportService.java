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
package com.dianping.cat.report.page.business.service;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Component;

import java.util.Date;
import java.util.List;


import com.dianping.cat.Cat;
import com.dianping.cat.consumer.business.BusinessAnalyzer;
import com.dianping.cat.consumer.business.BusinessReportMerger;
import com.dianping.cat.consumer.business.model.entity.BusinessReport;
import com.dianping.cat.consumer.business.model.transform.DefaultNativeParser;
import com.dianping.cat.mybatis.data.HourlyReportDO;
import com.dianping.cat.mybatis.data.HourlyReportContentDO;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.report.service.AbstractReportService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class BusinessReportService extends AbstractReportService<BusinessReport> {

	@Override
	public BusinessReport makeReport(String domain, Date start, Date end) {
		BusinessReport report = new BusinessReport(domain);

		report.setStartTime(start);
		report.setEndTime(end);
		return report;
	}

	@Override
	public BusinessReport queryDailyReport(String domain, Date start, Date end) {
		throw new UnsupportedOperationException("Business report don't support daily report");
	}

	@Override
	public BusinessReport queryHourlyReport(String domain, Date start, Date end) {
		BusinessReportMerger merger = new BusinessReportMerger(new BusinessReport(domain));
		long startTime = start.getTime();
		long endTime = end.getTime();
		String name = BusinessAnalyzer.ID;

		for (; startTime < endTime; startTime = startTime + TimeHelper.ONE_HOUR) {
			Date period = new Date(startTime);
			List<HourlyReportDO> reports = null;

			try {
				reports = hourlyReportRepository.findAllByDomainNamePeriod(period, domain, name);
			} catch (RuntimeException e) {
				log.warn("BusinessReportService.queryHourlyReport failed.", e);
				Cat.logError(e);
			}
			if (reports != null) {
				for (HourlyReportDO report : reports) {
					try {
						BusinessReport reportModel = queryFromHourlyBinary(report.getId(), period, domain);
						reportModel.accept(merger);
					} catch (EmptyResultDataAccessException e) {
						log.warn("No matching record in BusinessReportService.queryHourlyReport.", e);
					} catch (Exception e) {
						log.warn("BusinessReportService.queryHourlyReport failed.", e);
						Cat.logError(e);
					}
				}
			}
		}
		BusinessReport businessReport = merger.getBusinessReport();

		businessReport.setStartTime(start);
		businessReport.setEndTime(new Date(end.getTime() - 1));

		return businessReport;
	}

	private BusinessReport queryFromHourlyBinary(long id, Date period, String domain) {
		HourlyReportContentDO content = hourlyReportContentRepository
								.findByPK(id, period);

		if (content != null) {
			return DefaultNativeParser.parse(content.getContent());
		} else {
			return new BusinessReport(domain);
		}
	}

	@Override
	public BusinessReport queryMonthlyReport(String domain, Date start) {
		throw new UnsupportedOperationException("Business report don't support monthly report");
	}

	@Override
	public BusinessReport queryWeeklyReport(String domain, Date start) {
		throw new UnsupportedOperationException("Business report don't support weekly report");
	}

}
