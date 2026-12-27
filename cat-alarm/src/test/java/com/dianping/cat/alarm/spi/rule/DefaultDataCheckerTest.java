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
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

import org.junit.Test;

import com.dianping.cat.alarm.rule.entity.Condition;
import com.dianping.cat.alarm.rule.entity.SubCondition;

public class DefaultDataCheckerTest {

	private final DefaultDataChecker m_checker = new DefaultDataChecker();

	private Condition buildCondition(int minute, String alertType, String... typeAndTexts) {
		Condition condition = new Condition();

		condition.setMinute(Integer.valueOf(minute));
		condition.setAlertType(alertType);

		for (int i = 0; i < typeAndTexts.length; i += 2) {
			condition.addSubCondition(new SubCondition().setType(typeAndTexts[i]).setText(typeAndTexts[i + 1]));
		}
		return condition;
	}

	@Test
	public void testCheckDataWithBaseline() {
		Condition condition = buildCondition(1, "error", "DescVal", "10");
		List<DataCheckEntity> alerts = m_checker.checkData(new double[] { 100, 100, 5 }, new double[] { 100, 100, 100 },
		      Collections.singletonList(condition));

		assertEquals(1, alerts.size());

		DataCheckEntity alert = alerts.get(0);

		assertTrue(alert.isTriggered());
		assertEquals("error", alert.getAlertLevel());
		assertTrue(alert.getContent().contains("[下降值:95 ]"));
		assertNotNull(alert.getAlertTime());
	}

	@Test
	public void testNoAlertWhenThresholdNotReached() {
		Condition condition = buildCondition(1, "warning", "DescVal", "10");
		List<DataCheckEntity> alerts = m_checker.checkData(new double[] { 100, 100, 95 }, new double[] { 100, 100, 100 },
		      Collections.singletonList(condition));

		assertTrue(alerts.isEmpty());
	}

	@Test
	public void testMinuteWindowSlicesOnlyLastValues() {
		Condition minuteOne = buildCondition(1, "error", "DescVal", "10");
		Condition minuteThree = buildCondition(3, "error", "DescVal", "10");
		double[] values = { 100, 100, 5 };
		double[] baseline = { 100, 100, 100 };

		assertEquals(1, m_checker.checkData(values, baseline, Collections.singletonList(minuteOne)).size());
		// with a 3 minute window the two unchanged minutes fail the condition
		assertTrue(m_checker.checkData(values, baseline, Collections.singletonList(minuteThree)).isEmpty());
	}

	@Test
	public void testMultipleConditionsAndSubConditions() {
		Condition error = buildCondition(2, "error", "DescVal", "10", "MaxVal", "300");
		Condition warning = buildCondition(2, "warning", "DescVal", "1000");
		List<DataCheckEntity> alerts = m_checker.checkData(new double[] { 500, 500 }, new double[] { 1000, 1000 },
		      Arrays.asList(error, warning));

		assertEquals(1, alerts.size());

		DataCheckEntity alert = alerts.get(0);

		assertEquals("error", alert.getAlertLevel());
		assertTrue(alert.getContent().contains("[下降值:500 "));
		assertTrue(alert.getContent().contains("[最大阈值: 300 ]"));
		assertTrue(alert.getContent().contains("<br/>"));
	}

	@Test
	public void testCheckDataWithoutBaseline() {
		Condition condition = buildCondition(2, "error", "MaxVal", "55");
		List<DataCheckEntity> alerts = m_checker.checkData(new double[] { 50, 60, 60 },
		      Collections.singletonList(condition));

		assertEquals(1, alerts.size());
		assertTrue(alerts.get(0).isTriggered());
	}

	@Test
	public void testOnlyCompleteWindowsCanTrigger() {
		Condition one = buildCondition(1, "warning", "MaxVal", "0.05");
		Condition three = buildCondition(3, "error", "MaxVal", "0.05");
		List<Condition> conditions = List.of(three, one);

		assertTrue(m_checker.checkData(new double[0], conditions).isEmpty());
		assertTrue(m_checker.checkData(new double[] { 0.06 }, List.of(buildCondition(0, "error", "MaxVal", "0.05")))
		      .isEmpty());
		for (double[] values : List.of(new double[] { 0.06 }, new double[] { 0.06, 0.06 })) {
			List<DataCheckEntity> results = m_checker.checkData(values, conditions);

			assertEquals(1, results.size());
			assertEquals("warning", results.get(0).getAlertLevel());
		}
		assertEquals(2, m_checker.checkData(new double[] { 0.05, 0.05, 0.05 }, conditions).size());
	}

	@Test
	public void testLegacyBaselineRulesUseAvailablePairs() {
		List<Condition> conditions = List.of(buildCondition(3, "error", "DescVal", "10"));
		double[] baseline = { 100, 100 };

		assertEquals(1, m_checker.checkData(new double[] { 5, 5 }, baseline, conditions).size());
		assertTrue(m_checker.checkData(new double[] { 95, 5 }, baseline, conditions).isEmpty());
	}

	@Test
	public void testStrictFailureRatioBoundary() {
		// MaxVal includes equality. Its smallest double above 5% implements a strict threshold.
		double above = Math.nextUp(0.05);
		List<Condition> conditions = List.of(buildCondition(3, "error", "MaxVal", Double.toString(above)));

		assertTrue(m_checker.checkData(new double[] { 0.05, 0.06, 0.06 }, conditions).isEmpty());
		assertTrue(m_checker.checkData(new double[] { 0.06, Double.NaN, 0.06 }, conditions).isEmpty());
		assertTrue(m_checker.checkData(new double[] { 0.06, Double.POSITIVE_INFINITY, 0.06 }, conditions).isEmpty());
		assertEquals(1, m_checker.checkData(new double[] { above, above, above }, conditions).size());
	}

	@Test
	public void testInvalidRuleTypeDoesNotAlert() {
		Condition unknownRule = buildCondition(1, "error", "NoSuchRule", "10");
		Condition invalidNumber = buildCondition(1, "error", "MaxVal", "not-a-number");

		assertTrue(m_checker.checkData(new double[] { 100 }, new double[] { 100 },
		      Collections.singletonList(unknownRule)).isEmpty());
		assertTrue(m_checker.checkData(new double[] { 100 }, new double[] { 100 },
		      Collections.singletonList(invalidNumber)).isEmpty());
	}

	@Test
	public void testCheckDataForApp() {
		Condition condition = buildCondition(1, "error", "MaxVal", "10");

		List<DataCheckEntity> triggered = m_checker.checkDataForApp(new double[] { 20 },
		      Collections.singletonList(condition));

		assertEquals(1, triggered.size());
		assertEquals("error", triggered.get(0).getAlertLevel());

		assertTrue(m_checker.checkDataForApp(new double[] { 5 }, Collections.singletonList(condition)).isEmpty());
	}

	@Test
	public void testDataCheckEntityDefaults() {
		DataCheckEntity entity = new DataCheckEntity(true, "content", "warning");

		assertTrue(entity.isTriggered());
		assertEquals("content", entity.getContent());
		assertEquals("warning", entity.getAlertLevel());

		entity.setContent("updated");
		assertEquals("updated", entity.getContent());
		assertFalse(new DataCheckEntity(false, "", "error").isTriggered());
	}
}
