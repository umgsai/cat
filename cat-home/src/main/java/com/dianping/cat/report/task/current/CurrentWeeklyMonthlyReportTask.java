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
package com.dianping.cat.report.task.current;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import com.dianping.cat.support.Threads.Task;

import com.dianping.cat.Cat;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.message.Transaction;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CurrentWeeklyMonthlyReportTask implements Task {
	private static CurrentWeeklyMonthlyReportTask instance = new CurrentWeeklyMonthlyReportTask();

	private List<CurrentWeeklyMonthlyTask> tasks = new ArrayList<CurrentWeeklyMonthlyTask>();

	private Set<String> registeredReports = new HashSet<String>();

	@Setter
	private List<String> domains;

	public static CurrentWeeklyMonthlyReportTask getInstance() {
		return instance;
	}

	@Override
	public String getName() {
		return "Cached-Report-Task";
	}

	public void register(CurrentWeeklyMonthlyTask handler) {
		synchronized (this) {
			String reportName = handler.getReportName();

			if (registeredReports.contains(reportName)) {
				log.warn("Skipped duplicate current weekly/monthly report task, reportName={}, taskCount={}.",
						reportName, tasks.size());
				return;
			}
			registeredReports.add(reportName);
			tasks.add(handler);
			log.info("Registered current weekly/monthly report task, reportName={}, taskCount={}.",
					reportName, tasks.size());
		}
	}

	private void reloadCurrentMonthly() {
		for (String domain : domains) {
			Transaction t = Cat.newTransaction("ReloadTask", "Reload-Month-" + domain);

			for (CurrentWeeklyMonthlyTask task : tasks) {
				try {
					log.info("Reloading current monthly report, reportName={}, domain={}.", task.getReportName(),
							domain);
					task.buildCurrentMonthlyTask(task.getReportName(), domain, TimeHelper.getCurrentMonth());
				} catch (Exception e) {
					log.error("Unable to reload current monthly report, reportName={}, domain={}.",
							task.getReportName(), domain, e);
					Cat.logError(e);
				}
			}

			t.setStatus(Transaction.SUCCESS);
			t.complete();
		}
	}

	private void reloadCurrentWeekly() {
		for (String domain : domains) {
			Transaction t = Cat.newTransaction("ReloadTask", "Reload-Week-" + domain);

			for (CurrentWeeklyMonthlyTask task : tasks) {
				try {
					log.info("Reloading current weekly report, reportName={}, domain={}.", task.getReportName(),
							domain);
					task.buildCurrentWeeklyTask(task.getReportName(), domain, TimeHelper.getCurrentWeek());
				} catch (Exception e) {
					log.error("Unable to reload current weekly report, reportName={}, domain={}.", task.getReportName(),
							domain, e);
					Cat.logError(e);
				}
			}

			t.setStatus(Transaction.SUCCESS);
			t.complete();
		}
	}

	@Override
	public void run() {
		log.info("Current weekly/monthly reload task started, domainCount={}, taskCount={}.",
				domains == null ? 0 : domains.size(), tasks.size());
		reloadCurrentWeekly();
		reloadCurrentMonthly();
		log.info("Current weekly/monthly reload task finished.");
	}

	@Override
	public void shutdown() {
	}

	public static interface CurrentWeeklyMonthlyTask {
		void buildCurrentMonthlyTask(String name, String domain, Date start);

		void buildCurrentWeeklyTask(String name, String domain, Date start);

		String getReportName();
	}

}
