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

import org.junit.Assert;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import com.dianping.cat.message.spi.DefaultMessageTree;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.report.ReportManager;
import com.dianping.cat.support.Threads;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AbstractMessageAnalyzerTest {
	@Test
	public void samplesFailuresAcrossActiveProcessingAndQueueDrain() {
		Logger logger = (Logger) LoggerFactory.getLogger(AbstractMessageAnalyzer.class);
		ListAppender<ILoggingEvent> events = new ListAppender<>();
		MockAnalyzer analyzer = new MockAnalyzer() {
			@Override
			protected boolean isTimeout() {
				return count >= 2;
			}
		};
		int failures = 10_001;
		MessageQueue queue = new DefaultMessageQueue(failures);

		for (int i = 0; i < failures; i++) {
			queue.offer(new DefaultMessageTree());
		}

		events.start();
		logger.addAppender(events);
		try {
			analyzer.analyze(queue);
		} finally {
			logger.detachAppender(events);
			events.stop();
		}

		Assert.assertEquals(failures, analyzer.count);
		Assert.assertEquals(2, events.list.size());
		Assert.assertTrue(events.list.get(0).getFormattedMessage().endsWith("errors=1."));
		Assert.assertTrue(events.list.get(1).getFormattedMessage().endsWith("errors=10000."));
		for (ILoggingEvent event : events.list) {
			Assert.assertEquals(Level.ERROR, event.getLevel());
			Assert.assertEquals(RuntimeException.class.getName(), event.getThrowableProxy().getClassName());
			Assert.assertTrue(event.getThrowableProxy().getStackTraceElementProxyArray().length > 0);
		}
	}

	@Test
	public void initializationPreservesAnalyzerPartitionAndWindow() {
		MockAnalyzer analyzer = new MockAnalyzer();
		analyzer.setIndex(3);
		analyzer.initialize(1738368000000L, 3600000L, 180000L);

		Assert.assertEquals(3, analyzer.index);
		Assert.assertEquals(1738368000000L, analyzer.getStartTime());
		Assert.assertEquals(3600000L, analyzer.duration);
		Assert.assertEquals(180000L, analyzer.getExtraTime());
	}

	@Test
	public void testTimeOut() throws InterruptedException {
		int queueSize = 1000;
		MessageQueue queue = new DefaultMessageQueue(queueSize);
		long time = System.currentTimeMillis();
		long start = time - time % (3600 * 1000L);

		MockAnalyzer analyzer = new MockAnalyzer();
		analyzer.initialize(start, 1000, 1000);

		Assert.assertEquals(true, analyzer.isActive());
		Assert.assertEquals(true, analyzer.isTimeout());

		int count = 2000;
		for (int i = 0; i < count; i++) {
			queue.offer(new DefaultMessageTree());
		}

		analyzer.analyze(queue);

		Assert.assertEquals(Math.min(queueSize, count), analyzer.count);
		Assert.assertEquals(true, analyzer.isActive());
		Assert.assertEquals(true, analyzer.isTimeout());

		Thread.sleep(2000);
		Assert.assertEquals(true, analyzer.isTimeout());
		Assert.assertEquals(1000, analyzer.getExtraTime());
		Assert.assertEquals(start, analyzer.getStartTime());
	}

	@Test
	public void testNotTimeOut() throws InterruptedException {
		MessageQueue queue = new DefaultMessageQueue(1000);
		long time = System.currentTimeMillis();
		long start = time - time % (3600 * 1000L);

		MockAnalyzer analyzer = new MockAnalyzer();
		analyzer.initialize(start, 60 * 60 * 1000, 1000);

		Assert.assertEquals(true, analyzer.isActive());
		Assert.assertEquals(false, analyzer.isTimeout());

		int count = 1000;
		for (int i = 0; i < count; i++) {
			queue.offer(new DefaultMessageTree());
		}
		Threads.forGroup().start(new ShutDown(analyzer));

		analyzer.analyze(queue);

		Assert.assertEquals(count, analyzer.count);
		Assert.assertEquals(false, analyzer.isTimeout());

		Thread.sleep(2000);
		Assert.assertEquals(false, analyzer.isTimeout());
	}

	public static class ShutDown implements Runnable {
		private MockAnalyzer analyzer;

		public ShutDown(MockAnalyzer analyzer) {
			this.analyzer = analyzer;
		}

		@Override
		public void run() {
			try {
				Thread.sleep(1000);
			} catch (InterruptedException e) {
				log.warn("ShutDown.run interrupted.", e);
			}
			analyzer.shutdown();
			Assert.assertEquals(true, analyzer.isActive());
		}

	}

	public static class MockAnalyzer extends AbstractMessageAnalyzer<Object> {

		public int count;

		@Override
		public void doCheckpoint(boolean atEnd) {
		}

		@Override
		public Object getReport(String domain) {
			return null;
		}

		@Override
		protected void process(MessageTree tree) {
			count++;
			throw new RuntimeException("this is for test, Please ignore it");
		}

		@Override
		protected void loadReports() {
		}

		@Override
		public ReportManager<?> getReportManager() {
			return null;
		}

		@Override
		public boolean isEligible(MessageTree tree) {
			return true;
		}
	}

}
