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
package com.dianping.cat.alarm.transform;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import org.junit.Test;
import org.xml.sax.SAXException;

import com.dianping.cat.alarm.policy.entity.AlertPolicy;
import com.dianping.cat.alarm.policy.entity.Group;
import com.dianping.cat.alarm.policy.entity.Level;
import com.dianping.cat.alarm.policy.entity.Type;
import com.dianping.cat.alarm.receiver.entity.AlertConfig;
import com.dianping.cat.alarm.receiver.entity.Receiver;
import com.dianping.cat.alarm.rule.entity.Condition;
import com.dianping.cat.alarm.rule.entity.Config;
import com.dianping.cat.alarm.rule.entity.MetricItem;
import com.dianping.cat.alarm.rule.entity.MonitorRules;
import com.dianping.cat.alarm.rule.entity.Rule;
import com.dianping.cat.alarm.rule.entity.SubCondition;
import com.dianping.cat.alarm.server.entity.ServerAlarmRuleConfig;
import com.dianping.cat.alarm.sender.entity.Par;
import com.dianping.cat.alarm.sender.entity.Sender;
import com.dianping.cat.alarm.sender.entity.SenderConfig;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class AlarmXmlTransformTest {

	private static String resource(String path) throws IOException {
		try (InputStream in = AlarmXmlTransformTest.class.getResourceAsStream(path)) {
			assertNotNull("missing resource " + path, in);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	@Test
	public void testAlertPolicyParseAndRoundTrip() throws Exception {
		String xml = resource("/config/alertPolicy.xml");
		AlertPolicy policy = com.dianping.cat.alarm.policy.transform.DefaultSaxParser.parse(xml);

		assertEquals(6, policy.getTypes().size());

		Type business = policy.findType("Business");

		assertNotNull(business);
		assertEquals(2, business.getGroups().size());

		Group demo = business.findGroup("demo-project1");

		assertNotNull(demo);

		Level error = demo.findLevel("error");

		assertNotNull(error);
		assertEquals("mail,weixin,sms", error.getSend());
		assertEquals(Integer.valueOf(5), error.getSuspendMinute());
		assertEquals(Integer.valueOf(5), business.findGroup("default").findLevel("warning").getSuspendMinute());
		assertEquals("Heartbeat", policy.findType("Heartbeat").getId());

		String serialized = policy.toString();
		AlertPolicy reparsed = com.dianping.cat.alarm.policy.transform.DefaultSaxParser.parse(serialized);

		assertEquals(policy, reparsed);
		assertTrue(serialized.contains("demo-project1"));
		assertEquals("demo-project1", policy.findType("Business").findOrCreateGroup("demo-project1").getId());
		assertEquals("default", policy.findType("Business").findGroup("default").getId());
	}

	@Test
	public void testAlertConfigParseAndRoundTrip() throws Exception {
		String xml = resource("/config/alertConfig.xml");
		AlertConfig config = com.dianping.cat.alarm.receiver.transform.DefaultSaxParser.parse(xml);

		assertEquals(5, config.getReceivers().size());

		Receiver business = config.findReceiver("Business");

		assertNotNull(business);
		assertTrue(business.isEnable());
		assertEquals(2, business.getEmails().size());
		assertEquals(2, business.getPhones().size());
		assertEquals("testUser1@test.com", business.getEmails().get(0));

		AlertConfig reparsed = com.dianping.cat.alarm.receiver.transform.DefaultSaxParser.parse(config.toString());

		assertEquals(config, reparsed);
	}

	@Test
	public void testSenderConfigParseAndRoundTrip() throws Exception {
		String xml = resource("/config/senderConfig.xml");
		SenderConfig config = com.dianping.cat.alarm.sender.transform.DefaultSaxParser.parse(xml);

		assertEquals(3, config.getSenders().size());

		Sender mail = config.findSender("mail");

		assertNotNull(mail);
		assertEquals("http://test/", mail.getUrl());
		assertEquals("post", mail.getType());
		assertEquals("200", mail.getSuccessCode());
		assertTrue(mail.isBatchSend());
		assertEquals(5, mail.getPars().size());

		Par first = mail.getPars().get(0);

		assertEquals("type=1500", first.getId());
		assertEquals("sms", config.findSender("sms").getId());

		SenderConfig reparsed = com.dianping.cat.alarm.sender.transform.DefaultSaxParser.parse(config.toString());

		assertEquals(config, reparsed);
	}

	@Test
	public void testMonitorRulesParseAndRoundTrip() throws Exception {
		String xml = resource("/config/monitor-rule.xml");
		MonitorRules rules = com.dianping.cat.alarm.rule.transform.DefaultSaxParser.parse(xml);

		assertEquals(1, rules.getRules().size());

		Rule rule = rules.findRule("DemoProject1:Metric:DemoMetric1");

		assertNotNull(rule);
		assertEquals(1, rule.getMetricItems().size());
		assertEquals(1, rule.getConfigs().size());

		MetricItem item = rule.getMetricItems().get(0);

		assertTrue(item.isMonitorCount());
		assertTrue(item.isMonitorSum());
		assertTrue(item.isMonitorAvg());
		assertEquals("SearchShop:Metric:arts-shop-sc", item.getMetricItemText());

		Config config = rule.getConfigs().get(0);

		assertEquals("00:00", config.getStarttime());
		assertEquals("24:00", config.getEndtime());
		assertEquals(1, config.getConditions().size());

		Condition condition = config.getConditions().get(0);

		assertEquals(Integer.valueOf(3), condition.getMinute());
		assertEquals("error", condition.getAlertType());
		assertEquals(2, condition.getSubConditions().size());

		SubCondition descVal = condition.getSubConditions().get(0);

		assertEquals("DescVal", descVal.getType());
		assertEquals("100.0", descVal.getText());

		MonitorRules reparsed = com.dianping.cat.alarm.rule.transform.DefaultSaxParser.parse(rules.toString());

		assertEquals(rules, reparsed);
	}

	@Test
	public void testMonitorRulesJsonRoundTrip() throws Exception {
		MonitorRules rules = com.dianping.cat.alarm.rule.transform.DefaultSaxParser
		      .parse(resource("/config/monitor-rule.xml"));
		String json = new com.dianping.cat.alarm.rule.transform.DefaultJsonBuilder().build(rules);

		assertTrue(json.contains("DemoProject1:Metric:DemoMetric1"));
		assertTrue(json.contains("DescVal"));

		MonitorRules parsed = com.dianping.cat.alarm.rule.transform.DefaultJsonParser.parse(MonitorRules.class, json);

		assertEquals(rules.findRule("DemoProject1:Metric:DemoMetric1").getId(),
		      parsed.findRule("DemoProject1:Metric:DemoMetric1").getId());
		assertEquals(rules.findRule("DemoProject1:Metric:DemoMetric1").getConfigs().get(0).getConditions().get(0)
		      .getSubConditions().get(0).getType(), parsed.findRule("DemoProject1:Metric:DemoMetric1").getConfigs()
		      .get(0).getConditions().get(0).getSubConditions().get(0).getType());
	}

	@Test
	public void testServerAlarmRuleParseAndRoundTrip() throws Exception {
		String xml = resource("/config/server-alarm-rule.xml");
		ServerAlarmRuleConfig config = com.dianping.cat.alarm.server.transform.DefaultSaxParser.parse(xml);

		assertEquals("CPUIdle", config.getId());
		assertEquals(2, config.getRules().size());

		com.dianping.cat.alarm.server.entity.Rule rule = config.getRules().get(0);

		assertEquals("00:00", rule.getStartTime());
		assertEquals("24:00", rule.getEndTime());
		assertEquals(2, rule.getConditions().size());

		com.dianping.cat.alarm.server.entity.Condition condition = rule.getConditions().get(0);

		assertEquals("1m", condition.getInterval());
		assertEquals(3, condition.getDuration());
		assertEquals("warning", condition.getAlertType());
		assertEquals(2, condition.getSubConditions().size());
		assertEquals("MaxVal", condition.getSubConditions().get(0).getType());
		assertEquals("2", condition.getSubConditions().get(0).getValue());
		assertEquals("2Gb", condition.getSubConditions().get(1).getValue());

		ServerAlarmRuleConfig reparsed = com.dianping.cat.alarm.server.transform.DefaultSaxParser
		      .parse(config.toString());

		assertEquals(config, reparsed);
	}

	@Test
	public void testServerAlarmRuleJsonRoundTrip() throws Exception {
		ServerAlarmRuleConfig config = com.dianping.cat.alarm.server.transform.DefaultSaxParser
		      .parse(resource("/config/server-alarm-rule.xml"));
		String json = new com.dianping.cat.alarm.server.transform.DefaultJsonBuilder().build(config);

		assertTrue(json.contains("CPUIdle"));

		ServerAlarmRuleConfig parsed = com.dianping.cat.alarm.server.transform.DefaultJsonParser
		      .parse(ServerAlarmRuleConfig.class, json);

		assertEquals("CPUIdle", parsed.getId());
		assertEquals(2, parsed.getRules().size());
		assertEquals("MaxVal", parsed.getRules().get(0).getConditions().get(0).getSubConditions().get(0).getType());
	}

	@Test
	public void testMonitorRuleParseFromTestResource() throws Exception {
		String xml = resource("/com/dianping/cat/config/monitor-rule.xml");
		MonitorRules rules = com.dianping.cat.alarm.rule.transform.DefaultSaxParser.parse(xml);

		assertEquals(1, rules.getRules().size());
		assertEquals("TestProject:Metric:TestMetric", rules.getRules().keySet().iterator().next());
		assertEquals("DescVal", rules.findRule("TestProject:Metric:TestMetric").getConfigs().get(0).getConditions()
		      .get(0).getSubConditions().get(0).getType());
	}

	@Test
	public void testPolicyParserRejectsInvalidDocuments() {
		try {
			com.dianping.cat.alarm.policy.transform.DefaultSaxParser.parse("<unknown/>");
			fail("expected SAXException for unknown root element");
		} catch (SAXException expected) {
			log.warn("Expected exception in AlarmXmlTransformTest.testPolicyParserRejectsInvalidDocuments.", expected);
		} catch (IOException unexpected) {
			log.warn("AlarmXmlTransformTest.testPolicyParserRejectsInvalidDocuments failed.", unexpected);
			fail("unexpected IO error: " + unexpected.getMessage());
		}

		try {
			com.dianping.cat.alarm.policy.transform.DefaultSaxParser
			      .parse("<alert-policy><type id=\"a\"><group id=\"b\"><unexpected/></group></type></alert-policy>");
			fail("expected SAXException for unexpected element");
		} catch (SAXException expected) {
			log.warn("Expected exception in AlarmXmlTransformTest.testPolicyParserRejectsInvalidDocuments.", expected);
		} catch (IOException unexpected) {
			log.warn("AlarmXmlTransformTest.testPolicyParserRejectsInvalidDocuments failed.", unexpected);
			fail("unexpected IO error: " + unexpected.getMessage());
		}

		try {
			com.dianping.cat.alarm.policy.transform.DefaultSaxParser.parse("<alert-policy>");
			fail("expected SAXException for malformed xml");
		} catch (SAXException expected) {
			log.warn("Expected exception in AlarmXmlTransformTest.testPolicyParserRejectsInvalidDocuments.", expected);
		} catch (IOException unexpected) {
			log.warn("AlarmXmlTransformTest.testPolicyParserRejectsInvalidDocuments failed.", unexpected);
			fail("unexpected IO error: " + unexpected.getMessage());
		}
	}
}
