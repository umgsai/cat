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
package com.dianping.cat.alarm.spi.receiver;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.dianping.cat.alarm.receiver.entity.Receiver;
import com.dianping.cat.alarm.spi.AlertChannel;
import com.dianping.cat.alarm.spi.config.AlertConfigManager;
import com.dianping.cat.mybatis.data.ProjectDO;
import com.dianping.cat.service.ProjectService;

public class ContactorTest {

	private static class TestContactor extends DefaultContactor {
		List<String> mails(Receiver receiver) {
			return buildDefaultMailReceivers(receiver);
		}

		List<String> phones(Receiver receiver) {
			return buildDefaultSMSReceivers(receiver);
		}

		List<String> weixins(Receiver receiver) {
			return buildDefaultWeixinReceivers(receiver);
		}

		List<String> dxs(Receiver receiver) {
			return buildDefaultDXReceivers(receiver);
		}

		List<String> splitValues(String value) {
			return split(value);
		}
	}

	private static class TestProjectContactor extends ProjectContactor {
		@Override
		public String getId() {
			return "Business";
		}
	}

	private ProjectContactor buildProjectContactor(Receiver receiver, ProjectDO project) {
		TestProjectContactor contactor = new TestProjectContactor();

		contactor.setConfigManager(new AlertConfigManager() {
			@Override
			public Receiver queryReceiverById(String id) {
				return receiver;
			}
		});
		contactor.setProjectService(new ProjectService() {
			@Override
			public ProjectDO findByDomain(String domainName) {
				return project;
			}
		});
		return contactor;
	}

	private Receiver buildReceiver(boolean enable) {
		Receiver receiver = new Receiver("Business");

		receiver.setEnable(Boolean.valueOf(enable));
		receiver.addEmail("receiver@test.com");
		receiver.addPhone("13800000000");
		receiver.addWeixin("weixin-open-id");
		receiver.addDx("dx-open-id");
		return receiver;
	}

	@Test
	public void testDefaultContactorBuilders() {
		TestContactor contactor = new TestContactor();
		Receiver receiver = buildReceiver(true);

		assertEquals(Collections.singletonList("receiver@test.com"), contactor.mails(receiver));
		assertEquals(Collections.singletonList("13800000000"), contactor.phones(receiver));
		assertEquals(Collections.singletonList("weixin-open-id"), contactor.weixins(receiver));
		assertEquals(Collections.singletonList("dx-open-id"), contactor.dxs(receiver));

		assertTrue(contactor.mails(null).isEmpty());
		assertTrue(contactor.phones(null).isEmpty());
		assertTrue(contactor.weixins(null).isEmpty());
		assertTrue(contactor.dxs(null).isEmpty());
	}

	@Test
	public void testSplitTrimsAndIgnoresEmptyTokens() {
		TestContactor contactor = new TestContactor();

		assertEquals(Arrays.asList("a", "b"), contactor.splitValues(" a, b ,, "));
		assertEquals(Arrays.asList("single"), contactor.splitValues("single"));
		assertTrue(contactor.splitValues(null).isEmpty());
		assertTrue(contactor.splitValues("").isEmpty());
	}

	@Test
	public void testProjectContactorCombinesReceiverAndProjectContacts() {
		Receiver receiver = buildReceiver(true);
		ProjectDO project = new ProjectDO();

		project.setDomain("demo");
		project.setEmail("owner1@test.com,owner2@test.com");
		project.setPhone("13900000000");

		ProjectContactor contactor = buildProjectContactor(receiver, project);

		assertEquals(Arrays.asList("receiver@test.com", "owner1@test.com", "owner2@test.com"),
		      contactor.queryEmailContactors("demo"));
		assertEquals(Arrays.asList("13800000000", "13900000000"), contactor.querySmsContactors("demo"));
		assertEquals(Arrays.asList("weixin-open-id", "owner1@test.com", "owner2@test.com"),
		      contactor.queryWeiXinContactors("demo"));
		assertEquals(Arrays.asList("dx-open-id", "owner1@test.com", "owner2@test.com"),
		      contactor.queryDXContactors("demo"));
	}

	@Test
	public void testProjectContactorDisabledReceiverProducesNoContacts() {
		Receiver receiver = buildReceiver(false);
		ProjectDO project = new ProjectDO();

		project.setEmail("owner@test.com");
		project.setPhone("13900000000");

		ProjectContactor contactor = buildProjectContactor(receiver, project);

		assertTrue(contactor.queryEmailContactors("demo").isEmpty());
		assertTrue(contactor.querySmsContactors("demo").isEmpty());
		assertTrue(contactor.queryWeiXinContactors("demo").isEmpty());
		assertTrue(contactor.queryDXContactors("demo").isEmpty());
	}

	@Test
	public void testProjectContactorWithoutReceiverOrProject() {
		Receiver receiver = buildReceiver(true);
		ProjectDO project = new ProjectDO();

		project.setEmail("owner@test.com");
		project.setPhone("13900000000");

		// missing receiver id falls back to defaults only, project lookup skipped for blank domain
		ProjectContactor noProject = buildProjectContactor(receiver, null);

		assertEquals(Collections.singletonList("receiver@test.com"),
		      noProject.queryEmailContactors("demo"));

		ProjectContactor noReceiver = buildProjectContactor(null, project);

		assertEquals(Arrays.asList("owner@test.com"), noReceiver.queryEmailContactors("demo"));
		assertEquals(Arrays.asList("13900000000"), noReceiver.querySmsContactors("demo"));

		ProjectContactor empty = buildProjectContactor(null, null);

		assertTrue(empty.queryEmailContactors("demo").isEmpty());
		assertTrue(empty.querySmsContactors("").isEmpty());
	}

	private Contactor fixedContactor(final String id) {
		return new Contactor() {
			@Override
			public String getId() {
				return id;
			}

			@Override
			public List<String> queryEmailContactors(String group) {
				return Collections.singletonList("mail:" + group);
			}

			@Override
			public List<String> queryWeiXinContactors(String group) {
				return Collections.singletonList("weixin:" + group);
			}

			@Override
			public List<String> querySmsContactors(String group) {
				return Collections.singletonList("sms:" + group);
			}

			@Override
			public List<String> queryDXContactors(String group) {
				return Collections.singletonList("dx:" + group);
			}
		};
	}

	@Test
	public void testContactorManagerDispatchesByChannel() {
		ContactorManager manager = new ContactorManager();
		Map<String, Contactor> contactors = new LinkedHashMap<String, Contactor>();

		contactors.put("Business", fixedContactor("Business"));
		manager.setContactors(contactors);

		assertEquals(Collections.singletonList("mail:g"), manager.queryReceivers("g", AlertChannel.MAIL, "Business"));
		assertEquals(Collections.singletonList("sms:g"), manager.queryReceivers("g", AlertChannel.SMS, "Business"));
		assertEquals(Collections.singletonList("weixin:g"),
		      manager.queryReceivers("g", AlertChannel.WEIXIN, "Business"));
		assertEquals(Collections.singletonList("dx:g"), manager.queryReceivers("g", AlertChannel.DX, "Business"));
	}

	@Test(expected = IllegalStateException.class)
	public void testContactorManagerUnknownType() {
		ContactorManager manager = new ContactorManager();

		manager.setContactors(new LinkedHashMap<String, Contactor>());
		manager.queryReceivers("g", AlertChannel.MAIL, "Business");
	}

	@Test(expected = UnsupportedOperationException.class)
	public void testContactorManagerViewIsUnmodifiable() {
		ContactorManager manager = new ContactorManager();

		manager.initialize();
		manager.getContactors().put("Business", fixedContactor("Business"));
	}

	@Test
	public void testContactorManagerBuildIgnoresInvalidEntries() throws Exception {
		ContactorManager manager = new ContactorManager();
		List<Contactor> list = new ArrayList<Contactor>();

		list.add(null);
		list.add(fixedContactor(""));
		list.add(fixedContactor("Business"));
		Contactor duplicate = fixedContactor("Business");

		list.add(duplicate);

		Field field = ContactorManager.class.getDeclaredField("contactorList");

		field.setAccessible(true);
		field.set(manager, list);
		manager.initialize();

		assertEquals(1, manager.getContactors().size());
		assertEquals(duplicate, manager.getContactors().get("Business"));
	}
}
