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
package com.dianping.cat.report.task.reload;

import java.util.List;

import jakarta.annotation.Resource;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.transaction.support.TransactionTemplate;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.mybatis.data.HourlyReportDO;
import com.dianping.cat.mybatis.data.HourlyReportContentDO;
import com.dianping.cat.mybatis.HourlyReportContentRepository;
import com.dianping.cat.mybatis.HourlyReportRepository;

public abstract class AbstractReportReloader implements ReportReloader {
	private static final Logger LOGGER = LoggerFactory.getLogger(AbstractReportReloader.class);

	@Resource
	protected HourlyReportRepository hourlyReportRepository;

	@Resource
	protected HourlyReportContentRepository hourlyReportContentRepository;

	@Resource
	protected ServerConfigManager serverConfigManager;

	@Resource
	private TransactionTemplate transactionTemplate;

	protected int getAnalyzerCount() {
		return serverConfigManager.getThreadsOfRealtimeAnalyzer(getId());
	}

	public boolean insertHourlyReport(ReportReloadEntity entity) {
		try {
			transactionTemplate.executeWithoutResult(status -> restore(entity));
			return true;
		} catch (RuntimeException e) {
			HourlyReportDO report = entity == null ? null : entity.getReport();
			LOGGER.error("Unable to insert reloaded hourly report, reloader={}, reportName={}, domain={}, period={}.",
					getId(), report == null ? null : report.getName(), report == null ? null : report.getDomain(),
					report == null ? null : report.getPeriod(), e);
			Cat.logError(e);
			return false;
		}
	}

	private void restore(ReportReloadEntity entity) {
		HourlyReportDO report = entity.getReport();
		List<Long> ids = hourlyReportRepository.lockSourceIds(report);

		// A normal checkpoint can store separate analyzer shards. A reload holds their merged snapshot.
		if (ids.size() > 1) {
			throw new IllegalStateException("Multiple hourly reports for source " + report.getIp() + ": " + ids);
		}
		if (ids.isEmpty()) {
			report.setId(null);
			hourlyReportRepository.insert(report);
		} else {
			report.setId(ids.get(0));
			// The checkpoint's native binary can retain more data than the local XML snapshot.
			if (hourlyReportContentRepository.exists(report.getId())) {
				return;
			}
		}

		HourlyReportContentDO content = hourlyReportContentRepository.createLocal();
		content.setReportId(report.getId());
		content.setContent(entity.getReportContent());
		content.setPeriod(report.getPeriod());
		hourlyReportContentRepository.insert(content);
	}

	@Override
	public boolean reload(long time) {
		try {
			LOGGER.info("Reloading hourly reports, reloader={}, time={}.", getId(), time);
			List<ReportReloadEntity> reports = loadReport(time);

			LOGGER.info("Loaded reports for reload, reloader={}, time={}, reportCount={}.", getId(), time,
					reports == null ? 0 : reports.size());
			boolean success = true;
			for (ReportReloadEntity entity : reports) {
				if (!insertHourlyReport(entity)) {
					success = false;
				}
			}
			return success;
		} catch (Exception e) {
			LOGGER.error("Unable to reload hourly reports, reloader={}, time={}.", getId(), time, e);
			Cat.logError(e);
			return false;
		}
	}

	public void setHourlyReportContentDao(HourlyReportContentRepository hourlyReportContentDao) {
		hourlyReportContentRepository = hourlyReportContentDao;
	}

	public void setHourlyReportDao(HourlyReportRepository hourlyReportDao) {
		hourlyReportRepository = hourlyReportDao;
	}

	public void setServerConfigManager(ServerConfigManager serverConfigManager) {
		this.serverConfigManager = serverConfigManager;
	}

}
