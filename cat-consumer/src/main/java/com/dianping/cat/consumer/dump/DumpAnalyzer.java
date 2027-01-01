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
package com.dianping.cat.consumer.dump;

import com.dianping.cat.Cat;
import com.dianping.cat.analysis.AbstractMessageAnalyzer;
import com.dianping.cat.analysis.ContainerMessageAnalyzerFactory;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.BufReleaseHelper;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;
import com.dianping.cat.report.ReportManager;
import com.dianping.cat.statistic.ServerStatisticManager;
import com.dianping.cat.support.Threads;
import jakarta.annotation.Resource;
import org.springframework.context.annotation.Scope;
import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.MessageDumper;
import com.dianping.cat.message.storage.MessageDumperManager;
import com.dianping.cat.message.storage.MessageFinderManager;

import java.util.concurrent.TimeUnit;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component(ContainerMessageAnalyzerFactory.ANALYZER_BEAN_PREFIX + DumpAnalyzer.ID)
@Scope("prototype")
public class DumpAnalyzer extends AbstractMessageAnalyzer<Object> {
	public static final String ID = "dump";


	@Setter
	@Resource(name = "serverStatisticManager")
	private ServerStatisticManager serverStatisticManager;

	@Setter
	@Resource(name = "messageDumperManager")
	private MessageDumperManager dumperManager;

	@Setter
	@Resource(name = "messageFinderManager")
	private MessageFinderManager finderManager;

	private int discardSize = 50000000;

	@Override
	@Resource(name = "serverConfigManager")
	public void setServerConfigManager(ServerConfigManager serverConfigManager) {
		super.setServerConfigManager(serverConfigManager);
	}

	private void closeStorage() {
		int hour = (int) TimeUnit.MILLISECONDS.toHours(m_startTime);
		Transaction t = Cat.newTransaction("Dumper", "Storage" + hour);

		try {
			finderManager.close(hour);
			dumperManager.close(hour);
			t.setStatus(Transaction.SUCCESS);
		} catch (Exception e) {
			log.error("Unable to close message storage, hour={}.", hour, e);
			t.setStatus(e);
		} finally {
			t.complete();
		}
	}

	@Override
	public synchronized void doCheckpoint(boolean atEnd) {
		if (atEnd) {
			Threads.forGroup("cat").start(new Runnable() {
				@Override
				public void run() {
					closeStorage();
				}
			});
		} else {
			closeStorage();
		}
	}

	@Override
	public Object getReport(String domain) {
		throw new UnsupportedOperationException("This should not be called!");
	}

	@Override
	public ReportManager<?> getReportManager() {
		return null;
	}

	@Override
	public void initialize(long startTime, long duration, long extraTime) {
		super.initialize(startTime, duration, extraTime);
		int hour = (int) TimeUnit.MILLISECONDS.toHours(startTime);

		dumperManager.findOrCreate(hour);
	}

	@Override
	protected void loadReports() {
		// do nothing
	}

	@Override
	public void process(MessageTree tree) {
		boolean handledByDumper = false;

		try {
			MessageId messageId = MessageId.parse(tree.getMessageId());

			if (!shouldDiscard(messageId)) {
				handledByDumper = processWithStorage(tree, messageId, messageId.getHour());
			}
		} catch (Exception e) {
			log.warn("Unable to dump message tree, domain={}, messageId={}.", tree.getDomain(), tree.getMessageId(), e);
		} finally {
			if (!handledByDumper) {
				BufReleaseHelper.release(tree.getBuffer());
			}
		}
	}

	private boolean processWithStorage(MessageTree tree, MessageId messageId, int hour) {
		MessageDumper dumper = dumperManager.find(hour);

		tree.setFormatMessageId(messageId);

		if (dumper != null) {
			dumper.process(tree);
			return true;
		} else {
			serverStatisticManager.addPigeonTimeError(1);
			return false;
		}
	}

	private boolean shouldDiscard(MessageId id) {
		int index = id.getIndex();

		return index > discardSize;
	}

}
