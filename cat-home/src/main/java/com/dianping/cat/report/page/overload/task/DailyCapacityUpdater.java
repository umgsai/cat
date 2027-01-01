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
package com.dianping.cat.report.page.overload.task;

import jakarta.annotation.Resource;

import java.util.List;

import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.stereotype.Component;

import com.dianping.cat.Cat;
import com.dianping.cat.mybatis.data.DailyReportDO;
import com.dianping.cat.mybatis.data.DailyReportContentDO;
import com.dianping.cat.mybatis.DailyReportContentRepository;
import com.dianping.cat.mybatis.DailyReportRepository;
import com.dianping.cat.mybatis.OverloadRepository;
import com.dianping.cat.mybatis.data.OverloadDO;

import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component(DailyCapacityUpdater.ID)
public class DailyCapacityUpdater implements CapacityUpdater {
	public static final String ID = "daily_capacity_updater";

	@Resource
	private DailyReportContentRepository dailyReportContentRepository;

	@Resource
	private DailyReportRepository dailyReportRepository;

	@Resource
	private OverloadRepository overloadRepository;

	@Setter
	@Accessors(prefix = "capacityUpdateStatus")
	@Resource
	private CapacityUpdateStatusManager capacityUpdateStatusManager;

	@Override
	public String getId() {
		return ID;
	}

	@Override
	public void updateDBCapacity() {
		long maxId = capacityUpdateStatusManager.getDailyStatus();
		log.info("Starting daily report capacity scan, startMaxId={}.", maxId);

		while (true) {
			List<DailyReportContentDO> reports = dailyReportContentRepository
									.findOverloadReport(maxId);

			for (DailyReportContentDO content : reports) {
				try {
					long reportId = content.getReportId();
					double contentLength = content.getContentLength();

					if (contentLength >= CapacityUpdater.CAPACITY) {
						OverloadDO overload = overloadRepository.createLocal();

						overload.setReportId(reportId);
						overload.setReportSize(contentLength);
						overload.setReportType(CapacityUpdater.DAILY_TYPE);

						try {
							DailyReportDO report = dailyReportRepository.findByPK(reportId);
							overload.setPeriod(report.getPeriod());
							overloadRepository.insert(overload);
						} catch (EmptyResultDataAccessException e) {
							log.warn("Daily report not found while recording overload report, reportId={}.", reportId, e);
						} catch (Exception e) {
							log.error("Unable to record daily overload report, reportId={}, contentLength={}.",
							      reportId, contentLength, e);
							Cat.logError(e);
						}
					}
				} catch (Exception ex) {
					log.error("Unable to process daily report capacity item, content={}.", content, ex);
					Cat.logError(ex);
				}
			}

			int size = reports.size();
			if (size == 0) {
				break;
			} else {
				maxId = reports.get(size - 1).getReportId();
			}
		}
		capacityUpdateStatusManager.updateDailyStatus(maxId);
		log.info("Finished daily report capacity scan, finalMaxId={}.", maxId);
	}

	public void setDailyReportContentDao(DailyReportContentRepository dailyReportContentDao) {
		this.dailyReportContentRepository = dailyReportContentDao;
	}

	public void setDailyReportDao(DailyReportRepository dailyReportDao) {
		this.dailyReportRepository = dailyReportDao;
	}

	public void setOverloadDao(OverloadRepository overloadDao) {
		this.overloadRepository = overloadDao;
	}

}
