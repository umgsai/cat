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

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

import com.dianping.cat.support.Threads.Task;

import com.dianping.cat.Cat;
import com.dianping.cat.CatConstants;
import com.dianping.cat.message.spi.MessageTree;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class PeriodTask implements Task {
	private MessageAnalyzer analyzer;

	private MessageQueue queue;

	private long startTime;

	private int queueOverflow;

	@Setter
	private int index;

	public PeriodTask(MessageAnalyzer analyzer, MessageQueue queue, long startTime) {
		this.analyzer = analyzer;
		this.queue = queue;
		this.startTime = startTime;
	}

	public boolean enqueue(MessageTree tree) {
		if (analyzer.isEligible(tree)) {
			boolean result = queue.offer(tree);

			if (!result) { // trace queue overflow
				queueOverflow++;

				if (queueOverflow % (10 * CatConstants.ERROR_COUNT) == 0) {
					String date = new SimpleDateFormat("yyyy-MM-dd HH:mm").format(new Date(analyzer.getStartTime()));

					log.warn("{} queue overflow number {} analyzer time:{}", analyzer.getClass().getSimpleName(),
					      queueOverflow, date);
				}
			}
			return result;
		} else {
			return true;
		}
	}

	public void finish() {
		try {
			analyzer.doCheckpoint(true);
			analyzer.destroy();
		} catch (Exception e) {
			log.error("Failed to finish period task, analyzer={}, startTime={}, index={}.",
			      analyzer.getClass().getSimpleName(), startTime, index, e);
			Cat.logError(e);
		}
	}

	public MessageAnalyzer getAnalyzer() {
		return analyzer;
	}

	@Override
	public String getName() {
		Calendar cal = Calendar.getInstance();

		cal.setTimeInMillis(startTime);
		return analyzer.getClass().getSimpleName() + "-" + cal.get(Calendar.HOUR_OF_DAY) + "-" + index;
	}

	@Override
	public void run() {
		try {
			analyzer.analyze(queue);
		} catch (Exception e) {
			log.error("Period task failed, analyzer={}, startTime={}, index={}.",
			      analyzer.getClass().getSimpleName(), startTime, index, e);
			Cat.logError(e);
		}
	}

	@Override
	public void shutdown() {
		if (analyzer instanceof AbstractMessageAnalyzer) {
			((AbstractMessageAnalyzer<?>) analyzer).shutdown();
		}
	}
}
