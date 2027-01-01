package com.dianping.cat.report.alert;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Date;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.dianping.cat.alarm.rule.entity.Condition;
import com.dianping.cat.alarm.rule.entity.Config;
import com.dianping.cat.alarm.spi.AlertType;
import com.dianping.cat.consumer.business.model.entity.BusinessReport;
import com.dianping.cat.helper.MetricType;
import com.dianping.cat.home.alert.summary.entity.Alert;
import com.dianping.cat.home.alert.summary.entity.AlertSummary;
import com.dianping.cat.report.alert.business.BusinessReportGroup;
import com.dianping.cat.report.alert.spi.AlarmRule;
import com.dianping.cat.report.alert.summary.build.AlertSummaryVisitor;

public class AlertFieldContractTest {
	@Test
	public void ruleUsesConstructorAndReplacementConfigs() throws Exception {
		Config config = new Config().addCondition(new Condition().setMinute(3)).addCondition(new Condition().setMinute(7));
		var metrics = Map.of(MetricType.COUNT, List.of(config));
		var configs = Map.of("^order-", metrics);
		AlarmRule rule = new AlarmRule(configs);

		assertSame(configs, rule.getConfigs());
		assertEquals(7, rule.calMaxRuleMinute());
		assertEquals(List.of(metrics), rule.findDetailRules("order-create"));
		assertTrue(rule.findDetailRules("login").isEmpty());
		assertEquals(void.class, AlarmRule.class.getMethod("setConfigs", Map.class).getReturnType());
		rule.setConfigs(Map.of());
		assertEquals(0, rule.calMaxRuleMinute());
		assertTrue(rule.findDetailRules("order-create").isEmpty());
	}

	@Test
	public void businessReportCombinesMinutesAcrossTheHour() {
		BusinessReport last = new BusinessReport("cat");
		BusinessReport current = new BusinessReport("cat");
		last.findOrCreateBusinessItem("orders").findOrCreateSegment(59).setCount(12).setSum(36);
		current.findOrCreateBusinessItem("orders").findOrCreateSegment(0).setCount(5).setAvg(2.5);
		BusinessReportGroup group = new BusinessReportGroup();

		assertSame(group, group.setLast(last).setCurrent(current).setDataReady(true));
		assertSame(last, group.getLast());
		assertSame(current, group.getCurrent());
		assertTrue(group.isDataReady());
		assertArrayEquals(new double[] { 0, 12, 5, 0 }, group.extractData(1, 4, "orders", MetricType.COUNT), 0);
		assertArrayEquals(new double[] { 36 }, group.extractData(-1, 1, "orders", MetricType.SUM), 0);
		assertArrayEquals(new double[] { 2.5 }, group.extractData(0, 1, "orders", MetricType.AVG), 0);
	}

	@Test
	public void summaryKeepsCategoriesAndQualifiesRemoteMetrics() {
		Date date = Date.from(LocalDateTime.of(2026, 12, 27, 9, 5).atZone(ZoneId.systemDefault()).toInstant());
		AlertSummary summary = new AlertSummary().setDomain("cat").setAlertDate(date);
		summary.findOrCreateCategory(AlertType.Business.getName())
		      .addAlert(new Alert().setDomain("cat").setMetric("orders").setAlertTime(date));
		summary.findOrCreateCategory(AlertType.Exception.getName())
		      .addAlert(new Alert().setDomain("billing").setMetric("timeouts").setAlertTime(date));
		AlertSummaryVisitor visitor = new AlertSummaryVisitor("cat");
		summary.accept(visitor);

		Map<Object, Object> result = visitor.getResult();
		assertEquals("cat", result.get("domain"));
		assertEquals("09:05", result.get("dateStr"));
		Map<?, ?> categories = (Map<?, ?>) result.get("categories");
		assertEquals(List.of("业务告警", "异常告警"), List.copyOf(categories.keySet()));
		assertEquals("orders", firstAlert(categories, "业务告警").get("metric"));
		assertEquals("billing<br>timeouts", firstAlert(categories, "异常告警").get("metric"));
	}

	private Map<?, ?> firstAlert(Map<?, ?> categories, String name) {
		List<?> alerts = (List<?>) categories.get(name);
		assertEquals(1, alerts.size());
		return (Map<?, ?>) alerts.getFirst();
	}
}
