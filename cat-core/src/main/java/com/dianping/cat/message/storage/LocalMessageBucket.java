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

import java.io.ByteArrayOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.Date;
import java.util.concurrent.atomic.AtomicBoolean;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import org.xerial.snappy.SnappyOutputStream;

import com.dianping.cat.message.CodecHandler;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.tree.MessageId;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalMessageBucket implements MessageBucket {
	public static final String ID = "local";

	private static final int MAX_BLOCK_SIZE = 1 << 16; // 64K

	@Setter
	private File baseDir = new File(".");

	private MessageBlockWriter writer;

	private AtomicBoolean dirty = new AtomicBoolean();

	private String dataFile;

	private long lastAccessTime;

	private OutputStream out;

	private ByteArrayOutputStream buf;

	private MessageBlock block;

	private int blockSize;

	@Override
	public void close() throws IOException {
		synchronized (this) {
			if (writer != null) {
				writer.close();
				out.close();
				buf.close();
				out = null;
				buf = null;
				writer = null;
			}
		}
	}

	@Override
	public MessageTree findById(String messageId) throws IOException {
		int index = MessageId.parse(messageId).getIndex();

		return findByIndex(index);
	}

	public MessageTree findByIndex(int index) throws IOException {
		File file = new File(baseDir, dataFile);
		MessageBlockReader reader = new MessageBlockReader(file);

		try {
			lastAccessTime = System.currentTimeMillis();

			byte[] data = reader.readMessage(index);

			if (data != null) {
				ByteBuf buf = ByteBufAllocator.DEFAULT.buffer(data.length);

				buf.writeBytes(data);
				return CodecHandler.decode(buf);
			} else {
				return null;
			}
		} catch (EOFException e) {
			log.warn("End of input in LocalMessageBucket.findByIndex.", e);
			return null;
		} finally {
			reader.close();
		}
	}

	public MessageBlock flushBlock() throws IOException {
		if (dirty.get()) {
			synchronized (this) {
				out.close();
				byte[] data = buf.toByteArray();

				try {
					block.setData(data);
					blockSize = 0;
					buf.reset();
					out = new SnappyOutputStream(buf);
					dirty.set(false);

					return block;
				} finally {
					block = new MessageBlock(dataFile);
				}
			}
		}
		return null;
	}

	@Override
	public long getLastAccessTime() {
		return lastAccessTime;
	}

	public MessageBlockWriter getWriter() {
		return writer;
	}

	@Override
	public void initialize(String dataFile) throws IOException {
		this.dataFile = dataFile;

		File file = new File(baseDir, dataFile);

		writer = new MessageBlockWriter(file);
		block = new MessageBlock(this.dataFile);
		buf = new ByteArrayOutputStream(16384);
		out = new SnappyOutputStream(buf);
	}

	public MessageBlock storeMessage(final ByteBuf buf, final MessageId id) throws IOException {
		synchronized (this) {
			try {
				int size = buf.readableBytes();

				dirty.set(true);
				lastAccessTime = System.currentTimeMillis();
				blockSize += size;
				block.addIndex(id.getIndex(), size);
				buf.getBytes(0, out, size); // write buffer and compress it

				if (blockSize >= MAX_BLOCK_SIZE) {
					return flushBlock();
				} else {
					return null;
				}
			} finally {
				// buf.release();
			}
		}
	}

	@Override
	public void initialize(String dataFile, Date date) throws IOException {
		initialize(dataFile);
	}

}
