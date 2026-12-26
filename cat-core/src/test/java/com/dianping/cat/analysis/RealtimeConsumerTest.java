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

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.message.spi.DefaultMessageTree;
import com.dianping.cat.statistic.ServerStatisticManager;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;

public class RealtimeConsumerTest {
	@Test
	public void adjacentPeriodsAssignTheHourBoundaryOnce() {
		long boundary = 482156L * RealtimeConsumer.HOUR;
		MessageAnalyzerManager analyzers = new EmptyAnalyzerManager();
		ServerStatisticManager statistics = new ServerStatisticManager();
		Period previous = new Period(boundary - RealtimeConsumer.HOUR, boundary, analyzers, statistics);
		Period current = new Period(boundary, boundary + RealtimeConsumer.HOUR, analyzers, statistics);

		Assert.assertTrue(previous.isIn(boundary - 1));
		Assert.assertFalse(current.isIn(boundary - 1));
		Assert.assertFalse(previous.isIn(boundary));
		Assert.assertTrue(current.isIn(boundary));
		Assert.assertTrue(current.isIn(boundary + 1));
	}

	@Test
	public void prepareAndRetirePeriodsOnceAcrossTheGraceWindow() {
		long hour = RealtimeConsumer.HOUR;
		long start = 482155L * hour;
		long boundary = start + hour;
		long grace = 3 * 60 * 1000L;
		PeriodStrategy strategy = new PeriodStrategy(hour, grace, grace);

		// A positive result starts a period, a negative result closes one, zero means no action.
		Assert.assertEquals(start, strategy.next(start));
		Assert.assertEquals(0, strategy.next(boundary - grace - 1));
		Assert.assertEquals(boundary, strategy.next(boundary - grace));
		Assert.assertEquals(0, strategy.next(boundary - grace + 1));
		Assert.assertEquals(0, strategy.next(boundary));
		Assert.assertEquals(0, strategy.next(boundary + grace - 1));
		Assert.assertEquals(-start, strategy.next(boundary + grace));
		Assert.assertEquals(0, strategy.next(boundary + grace + 1));
	}

	@Test
	public void releaseBufferWhenRealtimePeriodMissing() throws Exception {
		ServerStatisticManager statisticManager = new ServerStatisticManager();
		RealtimeConsumer consumer = new RealtimeConsumer();
		ByteBuf buffer = Unpooled.buffer(4);
		DefaultMessageTree tree = new DefaultMessageTree();

		consumer.setServerStateManager(statisticManager);
		setField(consumer, "periodManager", new PeriodManager(RealtimeConsumer.HOUR, new EmptyAnalyzerManager(),
		      statisticManager));
		setField(consumer, "initialized", true);
		tree.setBuffer(buffer);

		consumer.consume(tree);

		Assert.assertEquals(0, buffer.refCnt());
	}

	private void setField(Object target, String field, Object value) throws Exception {
		Field declaredField = target.getClass().getDeclaredField(field);

		declaredField.setAccessible(true);
		declaredField.set(target, value);
	}

	private static class EmptyAnalyzerManager implements MessageAnalyzerManager {
		@Override
		public List<MessageAnalyzer> getAnalyzer(String name, long startTime) {
			return Collections.emptyList();
		}

		@Override
		public List<String> getAnalyzerNames() {
			return Collections.emptyList();
		}
	}
}
