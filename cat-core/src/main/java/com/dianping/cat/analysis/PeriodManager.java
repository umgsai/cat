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
package com.dianping.cat.analysis;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import com.dianping.cat.Cat;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PeriodManager implements Task {
	public static long extraTimeMillis = 3 * 60 * 1000L;

	private PeriodStrategy strategy;

	private List<Period> periods = new ArrayList<Period>();

	private boolean active;

	private MessageAnalyzerManager analyzerManager;

	private ServerStatisticManager serverStateManager;

	public PeriodManager(long duration, MessageAnalyzerManager analyzerManager,	ServerStatisticManager serverStateManager) {
		strategy = new PeriodStrategy(duration, extraTimeMillis, extraTimeMillis);
		active = true;
		this.analyzerManager = analyzerManager;
		this.serverStateManager = serverStateManager;
	}

	private void endPeriod(long startTime) {
		int len = periods.size();

		for (int i = 0; i < len; i++) {
			Period period = periods.get(i);

			if (period.isIn(startTime)) {
				period.finish();
				periods.remove(i);
				break;
			}
		}
	}

	public Period findPeriod(long timestamp) {
		for (Period period : periods) {
			if (period.isIn(timestamp)) {
				return period;
			}
		}

		return null;
	}

	@Override
	public String getName() {
		return "RealtimeConsumer-PeriodManager";
	}

	public void init() {
		long startTime = strategy.next(System.currentTimeMillis());

		startPeriod(startTime);
	}

	@Override
	public void run() {
		while (active) {
			try {
				long now = System.currentTimeMillis();
				long value = strategy.next(now);

				if (value > 0) {
					startPeriod(value);
				} else if (value < 0) {
					// last period is over,make it asynchronous
					Threads.forGroup("cat").start(new EndTaskThread(-value));
				}
			} catch (Throwable e) {
				log.error("Realtime period manager failed.", e);
				Cat.logError(e);
			}

			try {
				Thread.sleep(1000L);
			} catch (InterruptedException e) {
				log.warn("PeriodManager.run interrupted.", e);
				break;
			}
		}
	}

	@Override
	public void shutdown() {
		active = false;
	}

	private void startPeriod(long startTime) {
		long endTime = startTime + strategy.getDuration();
		Period period = new Period(startTime, endTime, analyzerManager, serverStateManager);

		periods.add(period);
		period.start();
	}

	private class EndTaskThread implements Task {

		private long startTime;

		public EndTaskThread(long startTime) {
			this.startTime = startTime;
		}

		@Override
		public String getName() {
			return "End-Consumer-Task";
		}

		@Override
		public void run() {
			endPeriod(startTime);
		}

		@Override
		public void shutdown() {
		}
	}
}
