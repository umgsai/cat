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
package com.dianping.cat.message.storage;

import java.io.RandomAccessFile;
import java.util.Date;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import com.dianping.cat.configuration.NetworkInterfaceManager;
import com.dianping.cat.message.tree.MessageId;

public class IndexTest {

	@Rule
	public TemporaryFolder directory = new TemporaryFolder();

	private String m_ip;

	private LocalStorageTestSupport m_storage;

	@Before
	public void before() throws Exception {
		m_storage = new LocalStorageTestSupport(directory.getRoot());
		m_ip = NetworkInterfaceManager.INSTANCE.getLocalHostAddress();
	}

	@After
	public void closeStorage() {
		m_storage.getIndexManager().close(Integer.MAX_VALUE);
		m_storage.getTokenMappingManager().close(Integer.MAX_VALUE);
	}

	@Test
	public void reopensLegacyMappingAndTokenFiles() throws Exception {
		int hour = 403899;
		MessageId from = MessageId.parse("from-0a260014-403899-4097");
		MessageId to = MessageId.parse("to-0a260015-403899-7");
		Index index = m_storage.getIndexManager().getIndex("from", m_ip, hour, true);
		index.map(from, to);
		closeStorage();

		// Legacy entries store the sequence first, followed by the packed token IDs, both little-endian.
		String path = m_storage.getPathBuilder().getPath("from", new Date(hour * 3600000L), m_ip, FileType.MAPPING);
		try (RandomAccessFile file = new RandomAccessFile(path, "r")) {
			Assert.assertEquals(-1L, file.readLong());
			Assert.assertEquals(0x0a260014, file.readInt());
			Assert.assertEquals(1, file.readInt());
			file.seek(32768 + 8);
			byte[] entry = new byte[8];
			file.readFully(entry);
			Assert.assertArrayEquals(new byte[] { 7, 0, 0, 0, 8, 0, 2, 0 }, entry);
		}

		m_storage = new LocalStorageTestSupport(directory.getRoot());
		Index reopened = m_storage.getIndexManager().getIndex("from", m_ip, hour, false);
		Assert.assertEquals(to, reopened.find(from));
	}

	@Test
	public void testMapAndLookups() throws Exception {
		int total = 15000;
		IndexManager manager = m_storage.getIndexManager();
		Index index = manager.getIndex("from", m_ip, 403899, true);

		for (int i = 1; i < total; i++) {
			MessageId from = MessageId.parse("from-0a260014-403899-" + i);
			MessageId to = MessageId.parse("to-0a260015-403899-" + i);

			index.map(from, to);
		}

		index = manager.getIndex("from", m_ip, 403899, true);
		for (int i = 1; i < total; i++) {
			MessageId from = MessageId.parse("from-0a260014-403899-" + i);
			MessageId expected = MessageId.parse("to-0a260015-403899-" + i);

			MessageId actual = index.find(from);
			Assert.assertEquals(expected, actual);
		}
	}

	@Test
	public void testMapAndLookupManyIps() throws Exception {
		IndexManager manager = m_storage.getIndexManager();
		Index index = manager.getIndex("from", m_ip, 403899, true);

		for (int i = 1; i < 150000; i++) {
			for (int ip = 0; ip < 10; ip++) {
				MessageId from = MessageId.parse("from-0a26000" + ip + "-403899-" + i);
				MessageId to = MessageId.parse("from-0a25000" + ip + "-403899-" + i);

				index.map(from, to);
			}
		}

		index = manager.getIndex("from", m_ip, 403899, true);
		for (int i = 1; i < 150000; i++) {

			for (int ip = 0; ip < 10; ip++) {
				MessageId from = MessageId.parse("from-0a26000" + ip + "-403899-" + i);
				MessageId expected = MessageId.parse("from-0a25000" + ip + "-403899-" + i);

				MessageId actual = index.find(from);

				Assert.assertEquals(expected, actual);
			}
		}
	}

}
