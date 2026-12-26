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
package com.dianping.cat;

import java.util.Locale;
import java.util.TimeZone;

import org.junit.BeforeClass;
import org.junit.runner.RunWith;
import org.junit.runners.Suite;
import org.junit.runners.Suite.SuiteClasses;

import com.dianping.cat.report.alert.ExtractDataTest;
import com.dianping.cat.report.alert.JudgeTimeTest;
import com.dianping.cat.report.alert.MetricIdAndRuleMappingTest;
import com.dianping.cat.report.alert.RuleConfigTest;
import com.dianping.cat.report.graph.ValueTranslaterTest;
import com.dianping.cat.report.page.cross.CrossReportMergerTest;
import com.dianping.cat.report.page.event.EventReportFilterTest;
import com.dianping.cat.report.page.event.EventTrendGraphBuilderTest;
import com.dianping.cat.report.page.problem.ProblemReportMergerTest;
import com.dianping.cat.report.page.problem.ProblemTrendGraphBuilderTest;
import com.dianping.cat.report.page.state.StateReportMergerTest;
import com.dianping.cat.report.page.transaction.PayloadTest;
import com.dianping.cat.report.page.transaction.TransactionReportFilterTest;
import com.dianping.cat.report.page.transaction.TransactionTrendGraphBuilderTest;
import com.dianping.cat.report.task.TaskConsumerTest;
import com.dianping.cat.report.task.TaskHelperTest;
import com.dianping.cat.report.task.event.EventGraphCreatorTest;
import com.dianping.cat.report.task.event.HistoryEventMergerTest;
import com.dianping.cat.report.task.heartbeat.HeartbeatDailyMergerTest;
import com.dianping.cat.report.task.heavy.HeavyReportBuilderTest;
import com.dianping.cat.report.task.metric.AlertConfigTest;
import com.dianping.cat.report.task.problem.ProblemReportDailyGraphCreatorTest;
import com.dianping.cat.report.task.problem.ProblemReportHourlyGraphCreatorTest;
import com.dianping.cat.report.task.service.ServiceReportMergerTest;
import com.dianping.cat.report.task.storage.HistoryStorageReportMergerTest;
import com.dianping.cat.report.task.transaction.HistoryTransactionMergerTest;
import com.dianping.cat.report.task.transaction.TransactionReportGraphCreatorTest;
import com.dianping.cat.HashTest;
import com.dianping.cat.home.spring.CatHomeSpringConfigurationTest;
import com.dianping.cat.home.spring.SpringMvcMigrationConfigurationTest;
import com.dianping.cat.home.spring.web.SpringMvcAlertControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcAlterationControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcBusinessControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcBusinessReportControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcCacheControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcConfigControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcCrossControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcDependencyControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcEventControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcHealthControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcHeartbeatControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcHomeControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcLoginControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcLogviewControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcMatrixControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcMigrationServletTest;
import com.dianping.cat.home.spring.web.SpringMvcModelControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcMonitorControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcOverloadControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcPermissionControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcPluginControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcProblemControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcProjectControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcRouterControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcStateControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcStatisticsControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcStorageControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcTopControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcTransactionControllerTest;
import com.dianping.cat.home.spring.web.SpringMvcVueControllerTest;
import com.dianping.cat.report.alert.FrontEndJsonTest;
import com.dianping.cat.report.alert.UserDefineRuleTest;
import com.dianping.cat.report.page.heartbeat.HeartbeatSvgGraphTest;
import com.dianping.cat.report.task.ReportFacadeTest;
import com.dianping.cat.report.task.utilization.UtilizationReportMergerTest;

@RunWith(Suite.class)
@SuiteClasses({

/* .report.graph */
						ValueTranslaterTest.class,

/* Report filters and merger */
						EventReportFilterTest.class,

						TransactionReportFilterTest.class,

						ProblemReportMergerTest.class,

/* . report.page.transcation */
						PayloadTest.class,

/* . report.page.cross */
						CrossReportMergerTest.class,

/* .report.task */
						TaskConsumerTest.class,

						TaskHelperTest.class,

						HistoryEventMergerTest.class,

						HistoryTransactionMergerTest.class,

						ProblemReportHourlyGraphCreatorTest.class,

						ProblemReportDailyGraphCreatorTest.class,

						TransactionReportGraphCreatorTest.class,

						EventGraphCreatorTest.class,

						StateReportMergerTest.class,

/* Graph */
						EventTrendGraphBuilderTest.class,

						ProblemTrendGraphBuilderTest.class,

						TransactionTrendGraphBuilderTest.class,

/* service */
						ServiceReportMergerTest.class,

						HistoryStorageReportMergerTest.class,

						AlertConfigTest.class,

						HeavyReportBuilderTest.class,

						RuleConfigTest.class,

						AlertConfigTest.class,

						HeartbeatDailyMergerTest.class,

						MetricIdAndRuleMappingTest.class,

						ExtractDataTest.class,

						JudgeTimeTest.class,

/* previously unregistered tests */
						HashTest.class,
						CatHomeSpringConfigurationTest.class,
						SpringMvcMigrationConfigurationTest.class,
						SpringMvcAlertControllerTest.class,
						SpringMvcAlterationControllerTest.class,
						SpringMvcBusinessControllerTest.class,
						SpringMvcBusinessReportControllerTest.class,
						SpringMvcCacheControllerTest.class,
						SpringMvcConfigControllerTest.class,
						SpringMvcCrossControllerTest.class,
						SpringMvcDependencyControllerTest.class,
						SpringMvcEventControllerTest.class,
						SpringMvcHealthControllerTest.class,
						SpringMvcHeartbeatControllerTest.class,
						SpringMvcHomeControllerTest.class,
						SpringMvcLoginControllerTest.class,
						SpringMvcLogviewControllerTest.class,
						SpringMvcMatrixControllerTest.class,
						SpringMvcMigrationServletTest.class,
						SpringMvcModelControllerTest.class,
						SpringMvcMonitorControllerTest.class,
						SpringMvcOverloadControllerTest.class,
						SpringMvcPermissionControllerTest.class,
						SpringMvcPluginControllerTest.class,
						SpringMvcProblemControllerTest.class,
						SpringMvcProjectControllerTest.class,
						SpringMvcRouterControllerTest.class,
						SpringMvcStateControllerTest.class,
						SpringMvcStatisticsControllerTest.class,
						SpringMvcStorageControllerTest.class,
						SpringMvcTopControllerTest.class,
						SpringMvcTransactionControllerTest.class,
						SpringMvcVueControllerTest.class,
						/* AlertTest 调用 Alert.run() 进入无限循环，非单元测试，不接入 */
						FrontEndJsonTest.class,
						/* com.dianping.cat.report.alert.SenderManagerTest 会真实发送邮件/短信，非单元测试，不接入 */
						/* SenderTest 会真实发送邮件/短信，依赖线上告警通道配置，不接入 */
						/* SenderManagerTest 会真实发送告警并依赖 MySQL，非单元测试，不接入 */
						/* SuspendTest 依赖告警配置且 sleep 65 秒，手工验证用，不接入 */
						UserDefineRuleTest.class,
						/* CapacityAnalyzer 依赖本地 MySQL 数据，非单元测试，不接入 */
						/* GraphBuilderTest 用固定 2013 年数据的手工分析工具，非单元测试，不接入 */
						/* MonthlyMaxTpsAnalyzer 依赖本地 MySQL 数据且耗时 4 分钟以上，不接入 */
						/* RouterBuilderTest 依赖本地 MySQL 数据，非单元测试，不接入 */
						/* TopologyGraphTest 依赖本地 MySQL 数据，非单元测试，不接入 */
						/* CrossTest 是 while(true) 的持续发消息压测脚本，非单元测试，不接入 */
						HeartbeatSvgGraphTest.class,
						/* ReportDaoTest 直接查询 MySQL，属于需要本地数据库的集成测试，不接入 */
						/* 以下 report.task 系列继承 SpringTaskTestSupport，依赖本地 MySQL（~/.cat/datasources.xml）*/
						ReportFacadeTest.class,
						/* ClientReportStatisticsTest 的 golden XML 断言对 double 精度敏感（12608.8 vs 12608.800000000001），固件过期，暂不接入 */
						UtilizationReportMergerTest.class })
public class AllTests {

	@BeforeClass
	public static void setUp() {
		TimeZone.setDefault(TimeZone.getTimeZone("Asia/Shanghai"));
		Locale.setDefault(Locale.CHINESE);
	}
}
