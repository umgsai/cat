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
package com.dianping.cat.message.storage.hdfs;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import com.dianping.cat.message.storage.FileType;
import com.dianping.cat.message.storage.PathBuilder;
import com.dianping.cat.message.storage.TokenMapping;

import com.dianping.cat.Cat;
import com.dianping.cat.helper.TimeHelper;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

/**
	* Supports up to 64K tokens mapping from <code>String</code> to <code>int</code>, or reverse by local file system.
	*/
@Slf4j
public class HdfsTokenMapping implements TokenMapping {
	private static final int BLOCK_SIZE = 32 * 1024;

	private static final String MAGIC_CODE = "TokenMapping"; // token mapping

	@Setter
	protected HdfsSystemManager fileSystemManager;

	@Setter
	private PathBuilder pathBuilder;

	private FSDataInputStream file;

	private List<String> tokens = new ArrayList<String>(1024);

	private Map<String, Integer> map = new HashMap<String, Integer>(1024);

	private int block;

	private ByteBuf data;

	private long lastAccessTime;

	@Override
	public void close() {
		try {
			file.close();
		} catch (IOException e) {
			log.warn("Failed to close a resource in HdfsTokenMapping.", e);
			Cat.logError(e);
		}

		tokens.clear();
		map.clear();
	}

	@Override
	public String find(int index) throws IOException {
		int len = tokens.size();

		if (index < len) {
			lastAccessTime = System.currentTimeMillis();

			return tokens.get(index);
		} else {
			return null;
		}
	}

	@Override
	public long getLastAccessTime() {
		return lastAccessTime;
	}

	private void loadFrom(ByteBuf buf, int length) throws IOException {
		int index = map.size();

		buf.writerIndex(length);

		while (buf.isReadable(2)) {
			short len = buf.readShort();

			if (len <= 0) {
				break;
			}

			byte[] data = new byte[len];

			buf.readBytes(data, 0, len);

			String token = new String(data, 0, len, "utf-8");

			tokens.add(token);
			map.put(token, index++);
		}

		buf.writerIndex(buf.readerIndex());
	}

	@Override
	public int map(String token) throws IOException {
		throw new RuntimeException("unsupport operation");
	}

	@Override
	public void open(int hour, String ip) throws IOException {
		String path = pathBuilder.getPath(null, new Date(hour * TimeHelper.ONE_HOUR), ip, FileType.TOKEN);
		FileSystem fs = fileSystemManager.getFileSystem();
		file = fs.open(new Path(path));

		data = Unpooled.buffer(BLOCK_SIZE);
		block = 0;

		while (true) {
			file.seek(1L * block * BLOCK_SIZE);

			int size = file.read(data.array());

			if (size < 0) {
				break;
			}

			loadFrom(data, size);
			data.clear();
			data.setZero(0, data.capacity());
			block++;
		}

		if (map.isEmpty()) {
			data.writeShort(MAGIC_CODE.length());
			data.writeBytes(MAGIC_CODE.getBytes());
			tokens.add(MAGIC_CODE);
			map.put(MAGIC_CODE, 0);
		}
	}

}
