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
package com.dianping.cat.report.page.state;

import java.util.Date;
import java.util.Set;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.state.model.entity.StateReport;
import com.dianping.cat.consumer.state.model.transform.DefaultSaxParser;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.report.page.state.task.HistoryStateReportMerger;

public class StateReportMergerTest {
	@Test
	public void shouldAggregateOnlySelectedDomainAndMachinesIntoHourlyGraph() {
		StateReport report = new StateReport("cat").setStartTime(new Date(0)).setEndTime(new Date(Constants.HOUR));
		long minute = TimeHelper.ONE_MINUTE;
		var first = report.findOrCreateMachine("10.0.0.1");
		first.findOrCreateProcessDomain("orders").findOrCreateDetail(minute).setTotal(7);
		first.findOrCreateProcessDomain("other").findOrCreateDetail(minute).setTotal(99);
		report.findOrCreateMachine("10.0.0.2").findOrCreateProcessDomain("orders").findOrCreateDetail(minute).setTotal(5);

		StateHourlyGraphVisitor all = new StateHourlyGraphVisitor(Constants.ALL, Set.of(), "orders:total", 3);
		report.accept(all);
		Assert.assertArrayEquals(new Double[] { 0.0, 12.0, 0.0 }, all.getData());
		Assert.assertEquals("cat", all.getStateReport().getDomain());
		Assert.assertEquals(12, all.getProcessDomain("orders").findDetail(minute).getTotal());

		StateHourlyGraphVisitor selected = new StateHourlyGraphVisitor("10.0.0.2", Set.of(), "orders:total", 3);
		report.accept(selected);
		Assert.assertArrayEquals(new Double[] { 0.0, 5.0, 0.0 }, selected.getData());
	}

	@Test
	public void testHistoryStateReportMerge() throws Exception {
		String oldXml = new String(getClass().getResourceAsStream("old.xml").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		String newXml = new String(getClass().getResourceAsStream("new.xml").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		StateReport reportOld = DefaultSaxParser.parse(oldXml);
		StateReport reportNew = DefaultSaxParser.parse(newXml);
		String expected = new String(getClass().getResourceAsStream("historyResult.xml").readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);

		HistoryStateReportMerger merger = new HistoryStateReportMerger(new StateReport(reportOld.getDomain()));

		reportOld.accept(merger);
		reportNew.accept(merger);

		Assert.assertEquals("Check the merge result!", expected.replaceAll("\r", ""),
								merger.getStateReport().toString().replaceAll("\r", ""));
		Assert.assertEquals("Source report is changed!", newXml.replaceAll("\r", ""),
								reportNew.toString().replaceAll("\r", ""));
		Assert.assertEquals("Source report is changed!", oldXml.replaceAll("\r", ""),
								reportOld.toString().replaceAll("\r", ""));
	}

}
