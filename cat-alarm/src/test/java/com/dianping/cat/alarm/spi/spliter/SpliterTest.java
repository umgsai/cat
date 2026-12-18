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
package com.dianping.cat.alarm.spi.spliter;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.junit.Test;

import com.dianping.cat.alarm.spi.AlertChannel;

public class SpliterTest {

	@Test
	public void testMailSpliterKeepsContentUnchanged() {
		MailSpliter spliter = new MailSpliter();
		String content = "a<br/>b<div>d</div><table><tr><td>t</td></tr></table>c";

		assertEquals("mail", spliter.getID());
		assertEquals(content, spliter.process(content));
	}

	@Test
	public void testSmsSpliter() {
		SmsSpliter spliter = new SmsSpliter();

		assertEquals("sms", spliter.getID());
		assertEquals("a bc", spliter.process("a<br/>b<div>d</div>c"));
		// sms splitter only strips div blocks, table blocks are kept
		assertEquals("x<table><tr><td>t</td></tr></table>y", spliter.process("x<table><tr><td>t</td></tr></table>y"));
	}

	@Test
	public void testWeixinSpliter() {
		WeixinSpliter spliter = new WeixinSpliter();

		assertEquals("weixin", spliter.getID());
		assertEquals("a\nbc", spliter.process("a<br/>b<div>d</div>c"));
		assertEquals("a\nbc", spliter.process("a<br/>b<table><tr><td>t</td></tr></table><div>d</div>c"));
	}

	@Test
	public void testDxSpliter() {
		DXSpliter spliter = new DXSpliter();

		assertEquals("dx", spliter.getID());
		assertEquals("a bc", spliter.process("a<br/>b<div>d</div>c"));
		assertEquals("xy", spliter.process("x<table><tr><td>t</td></tr></table>y"));
	}

	@Test
	public void testSpliterManagerDispatch() {
		SpliterManager manager = new SpliterManager();

		manager.initialize();

		Map<String, Spliter> spliters = new LinkedHashMap<String, Spliter>();

		spliters.put("mail", new MailSpliter());
		spliters.put("sms", new SmsSpliter());
		manager.setSpliters(spliters);

		assertEquals(2, manager.getSpliters().size());
		assertEquals("a<br/>b", manager.process("a<br/>b", AlertChannel.MAIL));
		assertEquals("a bc", manager.process("a<br/>b<div>d</div>c", AlertChannel.SMS));
	}

	@Test(expected = IllegalStateException.class)
	public void testSpliterManagerUnknownChannel() {
		SpliterManager manager = new SpliterManager();

		manager.setSpliters(new LinkedHashMap<String, Spliter>());
		manager.process("content", AlertChannel.DX);
	}

	@Test(expected = UnsupportedOperationException.class)
	public void testSpliterManagerViewIsUnmodifiable() {
		SpliterManager manager = new SpliterManager();

		manager.initialize();
		manager.getSpliters().put("mail", new MailSpliter());
	}

	@Test
	public void testSpliterManagerBuildIgnoresInvalidEntries() throws Exception {
		SpliterManager manager = new SpliterManager();
		List<Spliter> list = new ArrayList<Spliter>();

		list.add(null);
		list.add(new Spliter() {
			@Override
			public String process(String content) {
				return content;
			}

			@Override
			public String getID() {
				return "";
			}
		});
		list.add(new MailSpliter());
		list.add(new MailSpliter());

		Field field = SpliterManager.class.getDeclaredField("spliterList");

		field.setAccessible(true);
		field.set(manager, list);
		manager.initialize();

		assertEquals(1, manager.getSpliters().size());
		assertTrue(manager.getSpliters().containsKey("mail"));

		// empty manager rejects every channel
		SpliterManager empty = new SpliterManager();

		empty.initialize();
		assertTrue(empty.getSpliters().isEmpty());
	}
}
