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
package com.dianping.cat.storage.message;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.HexFormat;

import org.junit.Assert;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;
import org.xerial.snappy.SnappyOutputStream;

import com.dianping.cat.message.storage.MessageBlock;
import com.dianping.cat.message.storage.MessageBlockReader;
import com.dianping.cat.message.storage.MessageBlockWriter;

public class MessageBlockTest {

	@Rule
	public TemporaryFolder folder = new TemporaryFolder();

	@Test
	public void testReadAndWrite() throws IOException {
		File dataFile = folder.newFile("messages");
		String data1 = "This is test data1";

		append(dataFile, 1, data1);
		MessageBlockReader reader = new MessageBlockReader(dataFile);
		try {
			Assert.assertArrayEquals(data1.getBytes(StandardCharsets.UTF_8), reader.readMessage(1));
		} finally {
			reader.close();
		}
	}

	@Test
	public void legacyGzipIndexesSurviveSnappyAppendAndReopen() throws IOException {
		File dataFile = folder.newFile("messages");
		File indexFile = folder.newFile("messages.idx");
		// Pre-existing GZIP block. IDs 0 and 1 start at uncompressed byte offsets 0 and 22.
		Files.write(dataFile.toPath(), HexFormat.of().parseHex("000000351f8b080000000000000a636060107adad7f6b47fd3"
		      + "8b758b9ef64ee54acb2c2a2e616060602b4e4dcecf4b0100f4559b4620000000"));
		Files.write(indexFile.toPath(), HexFormat.of().parseHex("000000000000000000000016"));

		append(dataFile, 2, "新订单", "last");
		MessageBlockReader reader = new MessageBlockReader(dataFile);
		try {
			Assert.assertArrayEquals("last".getBytes(StandardCharsets.UTF_8), reader.readMessage(3));
			Assert.assertArrayEquals("second".getBytes(StandardCharsets.UTF_8), reader.readMessage(1));
			Assert.assertArrayEquals("新订单".getBytes(StandardCharsets.UTF_8), reader.readMessage(2));
			Assert.assertArrayEquals("历史订单\nfirst".getBytes(StandardCharsets.UTF_8), reader.readMessage(0));
		} finally {
			reader.close();
		}
	}

	private void append(File dataFile, int firstIndex, String... messages) throws IOException {
		MessageBlock block = new MessageBlock(dataFile.getPath());
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (DataOutputStream out = new DataOutputStream(new SnappyOutputStream(bytes))) {
			for (int i = 0; i < messages.length; i++) {
				byte[] content = messages[i].getBytes(StandardCharsets.UTF_8);
				out.writeInt(content.length);
				out.write(content);
				block.addIndex(firstIndex + i, Integer.BYTES + content.length);
			}
		}
		block.setData(bytes.toByteArray());
		MessageBlockWriter writer = new MessageBlockWriter(dataFile);
		try {
			writer.writeBlock(block);
		} finally {
			writer.close();
		}
	}
}
