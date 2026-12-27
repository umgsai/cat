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
package com.dianping.cat.alarm.spi.config;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;
import org.springframework.dao.EmptyResultDataAccessException;

import com.dianping.cat.alarm.policy.entity.AlertPolicy;
import com.dianping.cat.alarm.policy.transform.DefaultSaxParser;
import com.dianping.cat.alarm.receiver.entity.AlertConfig;
import com.dianping.cat.alarm.receiver.entity.Receiver;
import com.dianping.cat.alarm.sender.entity.Sender;
import com.dianping.cat.alarm.spi.AlertChannel;
import com.dianping.cat.config.content.ContentFetcher;
import com.dianping.cat.mybatis.ConfigRepository;
import com.dianping.cat.mybatis.data.ConfigDO;

public class AlarmConfigManagersTest {

	private static class StubConfigRepository extends ConfigRepository {
		private final Map<String, String> m_contents = new HashMap<String, String>();

		private final List<ConfigDO> m_inserted = new ArrayList<ConfigDO>();

		private ConfigDO m_updated;

		StubConfigRepository put(String name, String content) {
			m_contents.put(name, content);
			return this;
		}

		@Override
		public ConfigDO findByName(String name) {
			String content = m_contents.get(name);

			if (content == null) {
				throw new EmptyResultDataAccessException(1);
			}

			ConfigDO config = new ConfigDO();

			config.setId(Long.valueOf(10L));
			config.setName(name);
			config.setContent(content);
			return config;
		}

		@Override
		public ConfigDO createLocal() {
			return new ConfigDO();
		}

		@Override
		public int insert(ConfigDO proto) {
			m_inserted.add(proto);

			if (proto.getId() == null) {
				proto.setId(Long.valueOf(11L));
			}
			return 1;
		}

		@Override
		public int updateByPK(ConfigDO proto) {
			m_updated = proto;
			return 1;
		}
	}

	private static String resource(String path) throws IOException {
		try (InputStream in = AlarmConfigManagersTest.class.getResourceAsStream(path)) {
			assertNotNull("missing resource " + path, in);
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	private static final ContentFetcher NO_FETCHER = new ContentFetcher() {
		@Override
		public String getConfigContent(String configName) {
			return null;
		}
	};

	@Test
	public void testAlertPolicyQueries() throws Exception {
		StubConfigRepository repository = new StubConfigRepository();

		repository.put("alertPolicy", resource("/config/alertPolicy.xml"));

		AlertPolicyManager manager = new AlertPolicyManager();

		manager.setConfigDao(repository);
		manager.setFetcher(NO_FETCHER);

		AlertPolicy policy = manager.getAlertPolicy();

		assertNotNull(policy);
		assertEquals(6, policy.getTypes().size());
		assertEquals(Arrays.asList(AlertChannel.MAIL, AlertChannel.WEIXIN),
		      manager.queryChannels("Business", "default", "warning"));
		assertEquals(Arrays.asList(AlertChannel.MAIL, AlertChannel.WEIXIN, AlertChannel.SMS),
		      manager.queryChannels("Business", "demo-project1", "error"));
		// unknown type falls back to default type
		assertEquals(Arrays.asList(AlertChannel.MAIL, AlertChannel.WEIXIN),
		      manager.queryChannels("Unknown", "default", "warning"));
		// unknown group falls back to default group of the type
		assertEquals(Arrays.asList(AlertChannel.MAIL, AlertChannel.WEIXIN),
		      manager.queryChannels("Business", "unknown-group", "warning"));
		// unknown level returns empty channels
		assertTrue(manager.queryChannels("Business", "default", "fatal").isEmpty());
		for (var type : policy.getTypes().values()) {
			for (var group : type.getGroups().values()) {
				for (var level : group.getLevels().values()) {
					assertEquals(Integer.valueOf(1), level.getRecoverMinute());
				}
			}
		}
		assertEquals(1, manager.queryRecoverMinute("Business", "default", "warning"));
		assertEquals(5, manager.querySuspendMinute("Business", "demo-project1", "error"));
		assertEquals(10, manager.querySuspendMinute("Heartbeat", "default", "warning"));
		assertEquals(0, manager.querySuspendMinute("Business", "default", "missing"));
		assertEquals(1, manager.queryRecoverMinute("Business", "default", "missing"));
	}

	@Test
	public void testLegacyAlertPolicyMinuteDefaults() {
		String xml = """
		      <alert-policy><type id="Transaction"><group id="default">
		        <level id="warning" send="mail,weixin" suspendMinute="5"/>
		        <level id="error" send="mail" recoverMinute="" suspendMinute=""/>
		        <level id="fatal" send="mail" recoverMinute="0"/>
		      </group></type></alert-policy>
		      """;
		StubConfigRepository repository = new StubConfigRepository().put("alertPolicy", xml);
		AlertPolicyManager manager = new AlertPolicyManager();
		manager.setConfigDao(repository);

		assertEquals(1, manager.queryRecoverMinute("Transaction", "cat", "warning"));
		assertEquals(5, manager.querySuspendMinute("Transaction", "cat", "warning"));
		assertEquals(1, manager.queryRecoverMinute("Transaction", "cat", "error"));
		assertEquals(0, manager.querySuspendMinute("Transaction", "cat", "error"));
		assertEquals(0, manager.queryRecoverMinute("Transaction", "cat", "fatal"));
		assertEquals(0, manager.querySuspendMinute("Transaction", "cat", "fatal"));
		assertNull(repository.m_updated);
	}

	@Test
	public void testAlertPolicyCustomRecoverMinuteAndInsert() throws Exception {
		StubConfigRepository repository = new StubConfigRepository();
		String xml = "<alert-policy><type id=\"Business\"><group id=\"default\">"
		      + "<level id=\"warning\" send=\"mail,weixin,sms\" suspendMinute=\"5\" recoverMinute=\"7\"/>"
		      + "</group></type></alert-policy>";

		repository.put("alertPolicy", xml);

		AlertPolicyManager manager = new AlertPolicyManager();

		manager.setConfigDao(repository);
		manager.setFetcher(NO_FETCHER);

		assertEquals(7, manager.queryRecoverMinute("Business", "default", "warning"));
		assertEquals(5, manager.querySuspendMinute("Business", "default", "warning"));
		assertEquals(Arrays.asList(AlertChannel.MAIL, AlertChannel.WEIXIN, AlertChannel.SMS),
		      manager.queryChannels("Business", "default", "warning"));

		assertFalse(manager.insert("not-a-valid-xml"));
		assertNull(repository.m_updated);

		String updatedXml = "<alert-policy><type id=\"Event\"><group id=\"default\">"
		      + "<level id=\"error\" send=\"sms\"/></group></type></alert-policy>";

		assertTrue(manager.insert(updatedXml));
		assertNotNull(repository.m_updated);
		assertEquals("alertPolicy", repository.m_updated.getName());
		assertEquals(Long.valueOf(10L), repository.m_updated.getId());
		assertEquals(Arrays.asList(AlertChannel.SMS), manager.queryChannels("Event", "default", "error"));
		assertEquals("Event", manager.getAlertPolicy().findType("Event").getId());
	}

	@Test
	public void testAlertPolicyFallsBackToDefaultContent() throws Exception {
		StubConfigRepository repository = new StubConfigRepository();
		AlertPolicyManager manager = new AlertPolicyManager();

		manager.setConfigDao(repository);
		manager.setFetcher(new ContentFetcher() {
			@Override
			public String getConfigContent(String configName) {
				assertEquals("alertPolicy", configName);
				return "<alert-policy><type id=\"default\"><group id=\"default\">"
				      + "<level id=\"warning\" send=\"mail\"/></group></type></alert-policy>";
			}
		});

		assertNotNull(manager.getAlertPolicy());
		assertEquals(1, repository.m_inserted.size());
		assertEquals("alertPolicy", repository.m_inserted.get(0).getName());
		assertEquals(Arrays.asList(AlertChannel.MAIL), manager.queryChannels("Missing", "default", "warning"));
	}

	@Test
	public void testAlertConfigQueriesAndToggle() throws Exception {
		String xml = resource("/config/alertConfig.xml");
		StubConfigRepository repository = new StubConfigRepository();

		repository.put("alertConfig", xml);

		AlertConfigManager manager = new AlertConfigManager();

		manager.setConfigDao(repository);
		manager.setFetcher(NO_FETCHER);

		AlertConfig config = manager.getAlertConfig();

		assertNotNull(config);
		assertEquals(5, config.getReceivers().size());

		Receiver business = manager.queryReceiverById("Business");

		assertNotNull(business);
		assertTrue(business.isEnable());
		assertEquals(Arrays.asList("testUser1@test.com", "testUser2@test.com"), business.getEmails());
		assertEquals(Arrays.asList("12345678901", "12345678902"), business.getPhones());
		assertNull(manager.queryReceiverById("Missing"));

		String offXml = manager.buildReceiverContentByOnOff(xml, "off");
		AlertConfig offConfig = com.dianping.cat.alarm.receiver.transform.DefaultSaxParser.parse(offXml);

		assertEquals(5, offConfig.getReceivers().size());
		for (Receiver receiver : offConfig.getReceivers().values()) {
			assertFalse(receiver.isEnable());
		}

		String onXml = manager.buildReceiverContentByOnOff(offXml, "on");
		AlertConfig onConfig = com.dianping.cat.alarm.receiver.transform.DefaultSaxParser.parse(onXml);

		for (Receiver receiver : onConfig.getReceivers().values()) {
			assertTrue(receiver.isEnable());
		}

		assertEquals(xml, manager.buildReceiverContentByOnOff(xml, ""));
		assertNull(manager.buildReceiverContentByOnOff("<broken>", "on"));
	}

	@Test
	public void testAlertConfigInsertAndRecoveryFromFetcher() throws Exception {
		StubConfigRepository repository = new StubConfigRepository();

		repository.put("alertConfig", resource("/config/alertConfig.xml"));

		AlertConfigManager manager = new AlertConfigManager();

		manager.setConfigDao(repository);
		manager.setFetcher(NO_FETCHER);

		String updatedXml = "<alert-config><receiver id=\"Only\" enable=\"true\">"
		      + "<email>only@test.com</email></receiver></alert-config>";

		assertFalse(manager.insert("<not-xml"));
		assertTrue(manager.insert(updatedXml));
		assertNotNull(repository.m_updated);
		assertEquals("alertConfig", repository.m_updated.getName());
		assertNotNull(manager.queryReceiverById("Only"));
		assertNull(manager.queryReceiverById("Business"));

		StubConfigRepository emptyRepository = new StubConfigRepository();
		AlertConfigManager fallbackManager = new AlertConfigManager();

		fallbackManager.setConfigDao(emptyRepository);
		fallbackManager.setFetcher(new ContentFetcher() {
			@Override
			public String getConfigContent(String configName) {
				return "<alert-config><receiver id=\"Fallback\" enable=\"true\">"
				      + "<email>fallback@test.com</email></receiver></alert-config>";
			}
		});

		assertNotNull(fallbackManager.queryReceiverById("Fallback"));
		assertEquals(1, emptyRepository.m_inserted.size());
		assertEquals("alertConfig", emptyRepository.m_inserted.get(0).getName());
	}

	@Test
	public void testSenderConfigQueriesInsertAndRemove() throws Exception {
		StubConfigRepository repository = new StubConfigRepository();

		repository.put("senderConfig", resource("/config/senderConfig.xml"));

		SenderConfigManager manager = new SenderConfigManager();

		manager.setConfigDao(repository);
		manager.setFetcher(NO_FETCHER);

		assertEquals(3, manager.getConfig().getSenders().size());

		Sender mail = manager.querySender("mail");

		assertNotNull(mail);
		assertEquals("http://test/", mail.getUrl());
		assertEquals("post", mail.getType());
		assertEquals("200", mail.getSuccessCode());
		assertTrue(mail.isBatchSend());
		assertEquals(5, mail.getPars().size());
		assertEquals("type=1500&key=title,body&re=test@test.com&to=${receiver}&value=${title},${content}",
		      manager.queryParString(mail));
		assertFalse(manager.querySender("sms").isBatchSend());
		assertNull(manager.querySender("missing"));

		Sender added = new Sender("custom").setUrl("http://custom/").setType("get").setSuccessCode("ok");

		assertTrue(manager.insert(added));
		assertNotNull(manager.querySender("custom"));
		assertEquals(Long.valueOf(10L), repository.m_updated.getId());

		assertTrue(manager.remove("sms"));
		assertNull(manager.querySender("sms"));
		assertEquals(3, manager.getConfig().getSenders().size());

		assertFalse(manager.insert("<sender-config-broken>"));
		assertTrue(manager.insert("<sender-config><sender id=\"xml\" url=\"http://xml/\" type=\"post\""
		      + " successCode=\"200\"><par id=\"a=1\"/></sender></sender-config>"));
		assertNotNull(manager.querySender("xml"));
		assertNull(manager.querySender("mail"));
	}

	@Test
	public void testAlertPolicyDefaultSaxParserRoundTrip() throws Exception {
		AlertPolicy policy = DefaultSaxParser.parse(resource("/config/alertPolicy.xml"));

		assertEquals(policy, DefaultSaxParser.parse(policy.toString()));
	}
}
