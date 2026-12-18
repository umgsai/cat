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
package com.dianping.cat.alarm.spi.rule;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import org.apache.commons.lang3.tuple.Pair;
import org.junit.Test;

public class RuleTypeTest {

	private static final double MB = 1024D * 1024D;

	private static final double GB = MB * 1024D;

	private static final double MINUTE = 60D;

	@Test
	public void testTypeLookup() {
		assertSame(RuleType.DecreasePercentage, RuleType.getByTypeId("DescPer"));
		assertSame(RuleType.DecreaseValue, RuleType.getByTypeId("DescVal"));
		assertSame(RuleType.IncreasePercentage, RuleType.getByTypeId("AscPer"));
		assertSame(RuleType.IncreaseValue, RuleType.getByTypeId("AscVal"));
		assertSame(RuleType.AbsoluteMaxValue, RuleType.getByTypeId("MaxVal"));
		assertSame(RuleType.AbsoluteMinValue, RuleType.getByTypeId("MinVal"));
		assertSame(RuleType.FluctuateIncreasePercentage, RuleType.getByTypeId("FluAscPer"));
		assertSame(RuleType.FluctuateDecreasePercentage, RuleType.getByTypeId("FluDescPer"));
		assertSame(RuleType.SumMaxValue, RuleType.getByTypeId("SumMaxVal"));
		assertSame(RuleType.SumMinValue, RuleType.getByTypeId("SumMinVal"));
		assertSame(RuleType.UserDefine, RuleType.getByTypeId("UserDefine"));
		assertNull(RuleType.getByTypeId("NotExist"));
	}

	@Test
	public void testDecreasePercentageRule() {
		Pair<Boolean, String> triggered = RuleType.DecreasePercentage.executeRule(new double[] { 30, 30 },
		      new double[] { 100, 100 }, "60");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[下降比:"));
		assertTrue(triggered.getValue().contains("70%"));
		assertTrue(triggered.getValue().contains("[下降百分比阈值: 60% ]"));

		assertFalse(RuleType.DecreasePercentage.executeRule(new double[] { 50, 30 }, new double[] { 100, 100 }, "60")
		      .getKey());

		// zero baseline must never trigger
		assertFalse(RuleType.DecreasePercentage.executeRule(new double[] { 0 }, new double[] { 0 }, "10").getKey());
	}

	@Test
	public void testDecreaseValueRule() {
		Pair<Boolean, String> triggered = RuleType.DecreaseValue.executeRule(new double[] { 20 },
		      new double[] { 100 }, "70");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[下降值:80 ]"));
		assertTrue(triggered.getValue().contains("[下降阈值: 70 ]"));

		assertFalse(RuleType.DecreaseValue.executeRule(new double[] { 50 }, new double[] { 100 }, "70").getKey());
	}

	@Test
	public void testIncreasePercentageRule() {
		Pair<Boolean, String> triggered = RuleType.IncreasePercentage.executeRule(new double[] { 200 },
		      new double[] { 100 }, "50");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[上升比:"));
		assertTrue(triggered.getValue().contains("100%"));
		assertTrue(triggered.getValue().contains("[上升百分比阈值: 50% ]"));

		assertFalse(RuleType.IncreasePercentage.executeRule(new double[] { 200 }, new double[] { 100 }, "150")
		      .getKey());
		assertFalse(RuleType.IncreasePercentage.executeRule(new double[] { 10 }, new double[] { 0 }, "10").getKey());
	}

	@Test
	public void testIncreaseValueRule() {
		Pair<Boolean, String> triggered = RuleType.IncreaseValue.executeRule(new double[] { 250 },
		      new double[] { 100 }, "100");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[上升值:150 ]"));
		assertTrue(triggered.getValue().contains("[上升阈值: 100 ]"));

		assertFalse(RuleType.IncreaseValue.executeRule(new double[] { 250 }, new double[] { 100 }, "200").getKey());
	}

	@Test
	public void testAbsoluteMaxValueRule() {
		Pair<Boolean, String> triggered = RuleType.AbsoluteMaxValue.executeRule(new double[] { 120, 150 }, null,
		      "100");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[最大阈值: 100 ]"));

		assertFalse(RuleType.AbsoluteMaxValue.executeRule(new double[] { 120, 80 }, null, "100").getKey());
	}

	@Test
	public void testAbsoluteMinValueRule() {
		Pair<Boolean, String> triggered = RuleType.AbsoluteMinValue.executeRule(new double[] { 50, 40 }, null, "60");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[最小阈值: 60 ]"));

		assertFalse(RuleType.AbsoluteMinValue.executeRule(new double[] { 50, 70 }, null, "60").getKey());
	}

	@Test
	public void testFluctuateIncreasePercentageRule() {
		// last value is the base, previous minute rose 100%
		Pair<Boolean, String> triggered = RuleType.FluctuateIncreasePercentage.executeRule(new double[] { 10, 20 },
		      null, "50");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[波动上升百分比:"));
		assertTrue(triggered.getValue().contains("100%"));

		assertFalse(RuleType.FluctuateIncreasePercentage.executeRule(new double[] { 10, 20 }, null, "150").getKey());
		assertFalse(RuleType.FluctuateIncreasePercentage.executeRule(new double[] { 20 }, null, "10").getKey());
	}

	@Test
	public void testFluctuateDecreasePercentageRule() {
		// last value is the base, previous minute dropped 50%
		Pair<Boolean, String> triggered = RuleType.FluctuateDecreasePercentage.executeRule(new double[] { 20, 10 },
		      null, "40");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[波动下降百分比:"));
		assertTrue(triggered.getValue().contains("50%"));

		assertFalse(RuleType.FluctuateDecreasePercentage.executeRule(new double[] { 20, 10 }, null, "60").getKey());
		assertFalse(RuleType.FluctuateDecreasePercentage.executeRule(new double[] { 10 }, null, "10").getKey());
	}

	@Test
	public void testSumMaxValueRule() {
		Pair<Boolean, String> triggered = RuleType.SumMaxValue.executeRule(new double[] { 30, 40, 50 }, null, "100");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[实际值总和:120] "));
		assertTrue(triggered.getValue().contains("[总和最大阈值: 100 ]"));

		assertFalse(RuleType.SumMaxValue.executeRule(new double[] { 30, 40, 50 }, null, "130").getKey());
	}

	@Test
	public void testSumMinValueRule() {
		Pair<Boolean, String> triggered = RuleType.SumMinValue.executeRule(new double[] { 10, 20, 30 }, null, "100");

		assertTrue(triggered.getKey());
		assertTrue(triggered.getValue().contains("[实际值总和:60] "));
		assertTrue(triggered.getValue().contains("[总和最小阈值: 100 ]"));

		assertFalse(RuleType.SumMinValue.executeRule(new double[] { 10, 20, 30 }, null, "50").getKey());
	}

	@Test
	public void testParseStringToDoubleWithUnits() {
		RuleType type = RuleType.AbsoluteMaxValue;

		assertEquals(12.5D, type.parseStringToDouble("12.5"), 0.0001D);
		assertEquals(2D * MINUTE * MB, type.parseStringToDouble("2Mb/s"), 0.0001D);
		assertEquals(2D * MINUTE * GB, type.parseStringToDouble("2Gb/s"), 0.0001D);
		assertEquals(2D * MINUTE * MB * 8, type.parseStringToDouble("2MB/s"), 0.0001D);
		assertEquals(2D * MINUTE * GB * 8, type.parseStringToDouble("2GB/s"), 0.0001D);
		assertEquals(2D * MB, type.parseStringToDouble("2Mb"), 0.0001D);
		assertEquals(2D * GB, type.parseStringToDouble("2Gb"), 0.0001D);
		assertEquals(2D * MB * 8, type.parseStringToDouble("2MB"), 0.0001D);
		assertEquals(2D * GB * 8, type.parseStringToDouble("2GB"), 0.0001D);
	}

	@Test
	public void testFormatValueWithUnits() {
		RuleType type = RuleType.AbsoluteMaxValue;

		assertEquals("100", type.convertDoubleToString(100D));
		assertEquals("1MB/s", type.convertDoubleToString(MINUTE * MB * 8));
		assertEquals("1GB/s", type.convertDoubleToString(MINUTE * GB * 8));
	}
}
