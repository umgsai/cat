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
package com.dianping.cat.alarm.spi;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.Before;
import org.junit.Test;
import org.slf4j.LoggerFactory;

import com.dianping.cat.alarm.rule.entity.Condition;
import com.dianping.cat.alarm.rule.entity.SubCondition;
import com.dianping.cat.alarm.service.AlertService;
import com.dianping.cat.alarm.spi.config.AlertPolicyManager;
import com.dianping.cat.alarm.spi.decorator.Decorator;
import com.dianping.cat.alarm.spi.decorator.DecoratorManager;
import com.dianping.cat.alarm.spi.receiver.ContactorManager;
import com.dianping.cat.alarm.spi.receiver.ProjectContactor;
import com.dianping.cat.alarm.spi.rule.DataCheckEntity;
import com.dianping.cat.alarm.spi.rule.DefaultDataChecker;
import com.dianping.cat.alarm.spi.sender.SendMessageEntity;
import com.dianping.cat.alarm.spi.sender.Sender;
import com.dianping.cat.alarm.spi.sender.SenderManager;
import com.dianping.cat.alarm.spi.spliter.MailSpliter;
import com.dianping.cat.alarm.spi.spliter.SpliterManager;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.mybatis.ConfigRepository;
import com.dianping.cat.mybatis.data.ConfigDO;
import com.dianping.cat.mybatis.data.ProjectDO;
import com.dianping.cat.service.ProjectService;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import ch.qos.logback.classic.spi.ILoggingEvent;
import ch.qos.logback.core.read.ListAppender;

public class AlertManagerTest {
	private static final String METRIC = "URL-checkout-failRatio";
	private static final String POLICY = """
	      <alert-policy><type id="Transaction"><group id="orders">
	        <level id="warning" send="mail"/>
	        <level id="error" send="mail" suspendMinute="5" recoverMinute="2"/>
	      </group></type></alert-policy>
	      """;

	private final AlertManager manager = new AlertManager();
	private final List<SendMessageEntity> messages = new ArrayList<>();
	private final List<Date> stored = new ArrayList<>();
	private Runnable duringRecovery;

	@Before
	public void configure() {
		AlertPolicyManager policies = new AlertPolicyManager();
		policies.setConfigDao(new ConfigRepository() {
			@Override
			public ConfigDO findByName(String name) {
				assertEquals("alertPolicy", name);
				ConfigDO config = new ConfigDO();
				config.setId(1L);
				config.setContent(POLICY);
				return config;
			}
		});
		manager.setPolicyManager(policies);
		manager.setContactorManager(projectContacts());

		DecoratorManager decorators = new DecoratorManager();
		decorators.setDecorators(Map.of("Transaction", new Decorator() {
			@Override
			public String generateTitle(AlertEntity alert) {
				return alert.getMetric();
			}

			@Override
			public String getId() {
				return "Transaction";
			}
		}));
		manager.setDecoratorManager(decorators);

		SpliterManager splitters = new SpliterManager();
		splitters.setSpliters(Map.of("mail", new MailSpliter()));
		manager.setSplitterManager(splitters);
		manager.setSenderManager(recordingMailSender());
		manager.setAlertService(new AlertService() {
			@Override
			public void insert(AlertEntity alert, SendMessageEntity message) {
				stored.add(alert.getDate());
			}
		});
	}

	private ContactorManager projectContacts() {
		ProjectContactor contactor = new ProjectContactor() {
			@Override
			public String getId() {
				return "Transaction";
			}
		};
		contactor.setProjectService(new ProjectService() {
			@Override
			public ProjectDO findByDomain(String domain) {
				assertEquals("orders", domain);
				ProjectDO project = new ProjectDO();
				project.setEmail("owner@example.test, ops@example.test, owner@example.test");
				return project;
			}
		});
		ContactorManager contacts = new ContactorManager();
		contacts.setContactors(Map.of(contactor.getId(), contactor));
		return contacts;
	}

	private SenderManager recordingMailSender() {
		SenderManager senders = new SenderManager();
		senders.setConfigManager(new ServerConfigManager() {
			@Override
			public boolean isSendMachine() {
				return true;
			}
		});
		senders.setSenders(Map.of("mail", new Sender() {
			@Override
			public String getId() {
				return "mail";
			}

			@Override
			public boolean send(SendMessageEntity message) {
				// AlertManager replaces the content with the database version after delivery.
				messages.add(new SendMessageEntity(message.getGroup(), message.getTitle(), message.getType(),
				      message.getContent(), List.copyOf(message.getReceivers())));
				if (duringRecovery != null && message.getTitle().startsWith("[告警恢复]")) {
					duringRecovery.run();
				}
				return true;
			}
		}));
		return senders;
	}

	private AlertEntity alert(long now) {
		return new AlertEntity().setDate(new Date(now)).setGroup("orders").setType("Transaction")
		      .setMetric(METRIC).setLevel("error").setContent("failure ratio");
	}

	@Test
	public void testThresholdSuppressionRecoveryAndRetrigger() {
		DefaultDataChecker checker = new DefaultDataChecker();
		Condition rule = new Condition().setMinute(3).setAlertType("error");
		rule.addSubCondition(new SubCondition().setType("MaxVal").setText(Double.toString(Math.nextUp(0.05))));
		double[] ratios = { 0.05, 0.06, 0.06, 0.06, 0.06, 0.01, 0.01, 0.06, 0.06, 0.06 };
		int[] expectedMessages = { 0, 0, 0, 1, 1, 1, 2, 2, 2, 3 };

		for (int minute = 1; minute <= ratios.length; minute++) {
			long now = TimeUnit.MINUTES.toMillis(minute);
			List<DataCheckEntity> results = checker.checkData(Arrays.copyOf(ratios, minute), List.of(rule));
			for (DataCheckEntity result : results) {
				manager.send(alert(now).setLevel(result.getAlertLevel()).setContent(result.getContent()), now);
			}
			manager.announceRecoveries(now);
			assertEquals("minute " + minute, expectedMessages[minute - 1], messages.size());
		}

		assertEquals(METRIC, messages.get(0).getTitle());
		assertTrue(messages.get(0).getContent().contains("[告警间隔时间]5分钟"));
		assertTrue(messages.get(1).getTitle().startsWith("[告警恢复]"));
		assertTrue(messages.get(1).getTitle().contains("[orders " + METRIC + "]"));
		assertEquals(METRIC, messages.get(2).getTitle());
		for (SendMessageEntity message : messages) {
			assertEquals("orders", message.getGroup());
			assertEquals("Transaction", message.getType());
			assertEquals(List.of("owner@example.test", "ops@example.test"), message.getReceivers());
		}
		assertEquals(List.of(new Date(TimeUnit.MINUTES.toMillis(4)), new Date(TimeUnit.MINUTES.toMillis(10))),
		      stored);
	}

	@Test
	public void testLegacyPolicyRecoversOnceWithoutWarnings() {
		Logger logger = (Logger) LoggerFactory.getLogger(AlertPolicyManager.class);
		ListAppender<ILoggingEvent> events = new ListAppender<>();
		events.start();
		logger.addAppender(events);
		try {
			long minute = TimeUnit.MINUTES.toMillis(1);
			manager.send(alert(0).setLevel("warning"), 0);
			manager.announceRecoveries(0);
			manager.announceRecoveries(minute - 1);
			assertEquals(1, messages.size());
			manager.announceRecoveries(minute);
			manager.announceRecoveries(2 * minute);
			assertEquals(2, messages.size());
			assertTrue(messages.get(1).getTitle().startsWith("[告警恢复]"));
			assertTrue(events.list.toString(), events.list.stream()
			      .noneMatch(event -> event.getLevel().isGreaterOrEqual(Level.WARN)));
		} finally {
			logger.detachAppender(events);
			events.stop();
		}
	}

	@Test
	public void testNewAlertDuringRecoveryKeepsItsOwnRecovery() {
		long next = TimeUnit.MINUTES.toMillis(5);
		manager.send(alert(0), 0);
		duringRecovery = () -> manager.send(alert(next), next);
		manager.announceRecoveries(next);
		duringRecovery = null;
		assertEquals(3, messages.size());
		assertEquals(METRIC, messages.get(2).getTitle());

		manager.announceRecoveries(next + TimeUnit.MINUTES.toMillis(2));
		assertEquals(4, messages.size());
		assertTrue(messages.get(3).getTitle().startsWith("[告警恢复]"));
	}
}
