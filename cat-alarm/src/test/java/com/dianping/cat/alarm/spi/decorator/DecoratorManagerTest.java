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
package com.dianping.cat.alarm.spi.decorator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertSame;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.tuple.Pair;
import org.junit.Test;

import com.dianping.cat.alarm.spi.AlertEntity;
import com.dianping.cat.alarm.spi.AlertType;

public class DecoratorManagerTest {

	private static class FakeDecorator extends Decorator {
		private final String m_id;

		FakeDecorator(String id) {
			m_id = id;
		}

		@Override
		public String generateTitle(AlertEntity alert) {
			return "T:" + alert.getMetric();
		}

		@Override
		public String getId() {
			return m_id;
		}
	}

	private AlertEntity buildAlert(String metric, String content) {
		return new AlertEntity().setType(AlertType.Business.getName()).setGroup("demo").setMetric(metric)
		      .setLevel("error").setContent(content);
	}

	@Test
	public void testGenerateTitleAndContent() {
		DecoratorManager manager = new DecoratorManager();
		Map<String, Decorator> decorators = new LinkedHashMap<String, Decorator>();

		decorators.put("Business", new FakeDecorator("Business"));
		manager.setDecorators(decorators);

		Pair<String, String> result = manager.generateTitleAndContent(buildAlert("metric1", "body"));

		assertEquals("T:metric1", result.getLeft());
		assertEquals("body", result.getRight());
	}

	@Test(expected = RuntimeException.class)
	public void testMissingDecoratorThrows() {
		DecoratorManager manager = new DecoratorManager();
		Map<String, Decorator> decorators = new LinkedHashMap<String, Decorator>();

		decorators.put("mail", new FakeDecorator("mail"));
		manager.setDecorators(decorators);
		manager.generateTitleAndContent(buildAlert("metric1", "body"));
	}

	@Test
	public void testBuildDecoratorsIgnoresInvalidEntries() throws Exception {
		DecoratorManager manager = new DecoratorManager();
		List<Decorator> list = new ArrayList<Decorator>();

		list.add(null);
		list.add(new FakeDecorator(""));
		list.add(new FakeDecorator("Business"));
		FakeDecorator duplicate = new FakeDecorator("Business");

		list.add(duplicate);

		Field field = DecoratorManager.class.getDeclaredField("decoratorList");

		field.setAccessible(true);
		field.set(manager, list);
		manager.initialize();

		assertEquals(1, manager.getDecorators().size());
		assertSame(duplicate, manager.getDecorators().get("Business"));
		assertTrue(manager.getDecorators().keySet().contains("Business"));
	}

	@Test(expected = UnsupportedOperationException.class)
	public void testDecoratorsViewIsUnmodifiable() {
		DecoratorManager manager = new DecoratorManager();

		manager.initialize();
		manager.getDecorators().put("Business", new FakeDecorator("Business"));
	}
}
