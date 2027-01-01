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

import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.report.ReportManager;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class AbstractMessageAnalyzer<R> implements MessageAnalyzer {
	public static final long MINUTE = 60 * 1000L;

	public static final long ONE_HOUR = 60 * 60 * 1000L;

	public static final long ONE_DAY = 24 * ONE_HOUR;

	@Setter
	protected ServerConfigManager serverConfigManager;

	protected long startTime;

	protected long duration;

	@Setter
	protected int index;

	private long extraTime;

	private long errors = 0;

	private AtomicBoolean active = new AtomicBoolean(true);

	@Override
	public void analyze(MessageQueue queue) {
		while (!isTimeout() && isActive()) {
			MessageTree tree = queue.poll();

			if (tree != null) {
				try {
					process(tree);
				} catch (Throwable e) {
					errors++;

					if (errors == 1 || errors % 10000 == 0) {
						log.error("Failed to process message tree, analyzer={}, domain={}, messageId={}, errors={}.",
						      getClass().getSimpleName(), tree.getDomain(), tree.getMessageId(), errors, e);
						Cat.logError(e);
					}
				}
			}
		}

		while (true) {
			MessageTree tree = queue.poll();

			if (tree != null) {
				try {
					process(tree);
				} catch (Throwable e) {
					errors++;

					if (errors == 1 || errors % 10000 == 0) {
						log.error("Failed to process remaining message tree, analyzer={}, domain={}, messageId={}, errors={}.",
						      getClass().getSimpleName(), tree.getDomain(), tree.getMessageId(), errors, e);
						Cat.logError(e);
					}
				}
			} else {
				break;
			}
		}
	}

	@Override
	public void destroy() {
		ReportManager<?> manager = this.getReportManager();

		if (manager != null) {
			manager.destroy();
		}
	}

	@Override
	public abstract void doCheckpoint(boolean atEnd);

	@Override
	public int getAnalyzerCount(String name) {
		return serverConfigManager.getThreadsOfRealtimeAnalyzer(name);
	}

	protected long getExtraTime() {
		return extraTime;
	}

	public abstract R getReport(String domain);

	@Override
	public long getStartTime() {
		return startTime;
	}

	@Override
	public void initialize(long startTime, long duration, long extraTime) {
		this.extraTime = extraTime;
		this.startTime = startTime;
		this.duration = duration;

		loadReports();
	}

	protected boolean isActive() {
		return active.get();
	}

	@Override
	public boolean isEligible(MessageTree tree) {
		return true;
	}

	protected boolean isLocalMode() {
		return serverConfigManager.isLocalMode();
	}

	protected boolean isTimeout() {
		long currentTime = System.currentTimeMillis();
		long endTime = startTime + duration + extraTime;

		return currentTime > endTime;
	}

	protected abstract void loadReports();

	protected abstract void process(MessageTree tree);

	public void shutdown() {
		active.set(false);
	}

}
