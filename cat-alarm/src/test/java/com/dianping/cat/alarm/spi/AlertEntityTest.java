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
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.util.Arrays;

import org.junit.Test;

import com.dianping.cat.alarm.spi.sender.SendMessageEntity;
import com.dianping.cat.helper.JsonBuilder;
import com.google.gson.JsonParser;

public class AlertEntityTest {

	private AlertEntity buildEntity(String group, String metric) {
		AlertEntity entity = new AlertEntity();

		entity.setType("Business").setGroup(group).setMetric(metric).setLevel("error");
		return entity;
	}

	@Test
	public void testAlertJsonAndSetterSignatures() throws Exception {
		String json = """
		      {"type":"Business","group":"cat","metric":"orders","level":"ERROR",
		       "contactGroup":"ops","paras":{"host":"localhost"}}
		      """;
		JsonBuilder builder = new JsonBuilder();
		AlertEntity entity = (AlertEntity) builder.parse(json, AlertEntity.class);

		assertEquals("ERROR:Business:cat:orders", entity.getKey());
		assertEquals("ops", entity.getContactGroup());
		assertEquals("localhost", entity.getPara("host"));
		assertEquals(JsonParser.parseString(json), JsonParser.parseString(builder.toJson(entity)));
		assertEquals(void.class, AlertEntity.class.getMethod("setContactGroup", String.class).getReturnType());
		assertSame(entity, entity.setGroup("other").setLevel(AlertLevel.WARNING).setMetric("latency"));
		assertEquals("WARNING:Business:other:latency", entity.getKey());
	}

	@Test
	public void testKeyAndAccessors() {
		AlertEntity entity = buildEntity("demo", "metric1");

		assertEquals("ERROR:Business:demo:metric1", entity.getKey());
		assertSame(AlertType.Business, entity.getType());
		assertSame(AlertLevel.ERROR, entity.getLevel());
		assertEquals("demo", entity.getGroup());
		assertEquals("metric1", entity.getMetric());
	}

	@Test
	public void testDomainAndContactGroupFallback() {
		AlertEntity entity = buildEntity("demo", "metric1");

		assertEquals("demo", entity.getDomain());
		assertEquals("demo", entity.getContactGroup());

		entity.setDomain("demo.example.com");
		entity.setContactGroup("contact-group");

		assertEquals("demo.example.com", entity.getDomain());
		assertEquals("contact-group", entity.getContactGroup());
	}

	@Test
	public void testEqualsAndHashCode() {
		AlertEntity first = buildEntity("demo", "metric1");
		AlertEntity second = buildEntity("demo", "metric1");
		AlertEntity other = buildEntity("demo", "metric2");

		assertEquals(first, second);
		assertEquals(first.hashCode(), second.hashCode());
		assertNotEquals(first, other);

		assertFalse(first.equals(buildEntity("other", "metric1")));
	}

	@Test
	public void testParas() {
		AlertEntity entity = buildEntity("demo", "metric1");

		entity.addPara("key1", "value1");
		assertEquals("value1", entity.getPara("key1"));
		assertNull(entity.getPara("missing"));
		assertEquals("value1", entity.getParas().get("key1"));
	}

	@Test
	public void testTypeLookup() {
		assertSame(AlertType.Business, AlertType.getTypeByName("Business"));
		assertSame(AlertType.HeartBeat, AlertType.getTypeByName("Heartbeat"));
		assertEquals("心跳告警", AlertType.HeartBeat.getTitle());
		assertNull(AlertType.getTypeByName("NotExist"));
	}

	@Test
	public void testLevelLookup() {
		assertSame(AlertLevel.ERROR, AlertLevel.findByName("error"));
		assertSame(AlertLevel.WARNING, AlertLevel.findByName("warning"));
		assertSame(AlertLevel.WARNING, AlertLevel.findByName("not-exist"));
		assertEquals("error", AlertLevel.ERROR.getLevel());
		assertEquals(2, AlertLevel.ERROR.getPriority());
		assertEquals(1, AlertLevel.WARNING.getPriority());
	}

	@Test
	public void testChannelLookup() {
		assertSame(AlertChannel.MAIL, AlertChannel.findByName("mail"));
		assertSame(AlertChannel.SMS, AlertChannel.findByName("sms"));
		assertSame(AlertChannel.WEIXIN, AlertChannel.findByName("weixin"));
		assertSame(AlertChannel.DX, AlertChannel.findByName("dx"));
		assertNull(AlertChannel.findByName("not-exist"));
		assertEquals("weixin", AlertChannel.WEIXIN.getName());
	}

	@Test
	public void testSendMessageReceiverString() {
		SendMessageEntity message = new SendMessageEntity("group", "title", "type", "content",
		      Arrays.asList("a@test.com", "b@test.com"));

		assertEquals("a@test.com,b@test.com", message.getReceiverString());
		assertEquals("title", message.getTitle());
		assertEquals("group", message.getGroup());
		assertEquals("type", message.getType());
		assertEquals("content", message.getContent());

		SendMessageEntity empty = new SendMessageEntity("group", "title", "type", "content",
		      Arrays.asList());

		assertEquals("", empty.getReceiverString());
	}
}
