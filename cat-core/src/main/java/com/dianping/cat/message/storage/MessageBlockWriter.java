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

import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;

public class MessageBlockWriter {
	private RandomAccessFile indexFile;

	private RandomAccessFile dataFile;

	private FileChannel indexChannel;

	private FileChannel dataChannel;

	private int blockAddress;

	public MessageBlockWriter(File dataFile) throws IOException {
		File indexFile = new File(dataFile.getAbsolutePath() + ".idx");

		dataFile.getParentFile().mkdirs();
		this.indexFile = new RandomAccessFile(indexFile, "rw");
		this.dataFile = new RandomAccessFile(dataFile, "rw");
		indexChannel = this.indexFile.getChannel();
		dataChannel = this.dataFile.getChannel();
		blockAddress = (int) this.dataFile.length();
		dataChannel.position(blockAddress);
	}

	public void close() throws IOException {
		synchronized (indexFile) {
			indexChannel.close();
			dataChannel.close();

			indexFile.close();
			dataFile.close();
		}
	}

	public synchronized void writeBlock(MessageBlock block) throws IOException {
		int len = block.getBlockSize();
		byte[] data = block.getData();
		int blockSize = 0;

		ByteBuffer buffer = ByteBuffer.allocate(4 + data.length);
		buffer.order(ByteOrder.BIG_ENDIAN);

		for (int i = 0; i < len; i++) {
			int seq = block.getIndex(i);
			int size = block.getSize(i);

			indexChannel.position(seq * 6L);

			buffer.putInt(blockAddress);
			buffer.putShort((short) blockSize);
			buffer.flip();
			indexChannel.write(buffer);

			blockSize += size;

			buffer.clear();
		}

		buffer = ByteBuffer.allocate(4 + data.length);
		buffer.order(ByteOrder.BIG_ENDIAN);
		buffer.putInt(data.length);
		buffer.put(data);
		buffer.flip();
		dataChannel.write(buffer);

		blockAddress += data.length + 4;
	}
}
