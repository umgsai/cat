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
package com.dianping.cat.alarm.spi.sender;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.dianping.cat.alarm.spi.AlertChannel;
import com.dianping.cat.config.server.ServerConfigManager;

public class SenderManagerTest {

	private static class RecordingSender implements Sender {
		private final String m_id;

		private boolean m_result;

		private SendMessageEntity m_last;

		private int m_count;

		RecordingSender(String id, boolean result) {
			m_id = id;
			m_result = result;
		}

		@Override
		public String getId() {
			return m_id;
		}

		@Override
		public boolean send(SendMessageEntity message) {
			m_last = message;
			m_count++;
			return m_result;
		}
	}

	private static class FixedConfigManager extends ServerConfigManager {
		private final boolean m_sendMachine;

		FixedConfigManager(boolean sendMachine) {
			m_sendMachine = sendMachine;
		}

		@Override
		public boolean isSendMachine() {
			return m_sendMachine;
		}
	}

	private SendMessageEntity buildMessage() {
		return new SendMessageEntity("group", "title", "type", "content", Arrays.asList("a@test.com"));
	}

	@Test
	public void testSendAlertDelegatesToMatchedSender() {
		SenderManager manager = new SenderManager();
		RecordingSender mail = new RecordingSender("mail", true);
		Map<String, Sender> senders = new LinkedHashMap<String, Sender>();

		senders.put("mail", mail);
		manager.setSenders(senders);
		manager.setConfigManager(new FixedConfigManager(true));

		SendMessageEntity message = buildMessage();

		assertTrue(manager.sendAlert(AlertChannel.MAIL, message));
		assertEquals(1, mail.m_count);
		assertSame(message, mail.m_last);
	}

	@Test
	public void testSendAlertReturnsSenderResult() {
		SenderManager manager = new SenderManager();
		RecordingSender mail = new RecordingSender("mail", false);
		Map<String, Sender> senders = new LinkedHashMap<String, Sender>();

		senders.put("mail", mail);
		manager.setSenders(senders);
		manager.setConfigManager(new FixedConfigManager(true));

		assertFalse(manager.sendAlert(AlertChannel.MAIL, buildMessage()));
		assertEquals(1, mail.m_count);
	}

	@Test
	public void testSendAlertSkipsWhenNotSendMachine() {
		SenderManager manager = new SenderManager();
		RecordingSender mail = new RecordingSender("mail", true);
		Map<String, Sender> senders = new LinkedHashMap<String, Sender>();

		senders.put("mail", mail);
		manager.setSenders(senders);
		manager.setConfigManager(new FixedConfigManager(false));

		assertFalse(manager.sendAlert(AlertChannel.MAIL, buildMessage()));
		assertEquals(0, mail.m_count);
	}

	@Test
	public void testSendAlertWithoutConfigManagerSkipsSending() {
		SenderManager manager = new SenderManager();
		RecordingSender mail = new RecordingSender("mail", true);
		Map<String, Sender> senders = new LinkedHashMap<String, Sender>();

		senders.put("mail", mail);
		manager.setSenders(senders);

		assertFalse(manager.sendAlert(AlertChannel.MAIL, buildMessage()));
		assertEquals(0, mail.m_count);
	}

	@Test
	public void testSendAlertWithMissingSender() {
		SenderManager manager = new SenderManager();

		manager.setSenders(new LinkedHashMap<String, Sender>());
		manager.setConfigManager(new FixedConfigManager(true));

		assertFalse(manager.sendAlert(AlertChannel.SMS, buildMessage()));
	}

	@Test
	public void testSendAlertSwallowsSenderException() {
		SenderManager manager = new SenderManager();
		Map<String, Sender> senders = new LinkedHashMap<String, Sender>();

		senders.put("mail", new Sender() {
			@Override
			public String getId() {
				return "mail";
			}

			@Override
			public boolean send(SendMessageEntity message) {
				throw new IllegalStateException("send failure");
			}
		});
		manager.setSenders(senders);
		manager.setConfigManager(new FixedConfigManager(true));

		assertFalse(manager.sendAlert(AlertChannel.MAIL, buildMessage()));
	}

	@Test(expected = UnsupportedOperationException.class)
	public void testSendersViewIsUnmodifiable() {
		SenderManager manager = new SenderManager();

		manager.initialize();
		manager.getSenders().put("mail", new RecordingSender("mail", true));
	}

	@Test
	public void testBuildSendersIgnoresInvalidEntries() throws Exception {
		SenderManager manager = new SenderManager();
		List<Sender> list = new ArrayList<Sender>();

		list.add(null);
		list.add(new RecordingSender("", true));
		list.add(new RecordingSender("mail", true));
		RecordingSender duplicate = new RecordingSender("mail", false);

		list.add(duplicate);

		Field field = SenderManager.class.getDeclaredField("senderList");

		field.setAccessible(true);
		field.set(manager, list);
		manager.initialize();

		assertEquals(1, manager.getSenders().size());
		assertSame(duplicate, manager.getSenders().get("mail"));
	}
}
