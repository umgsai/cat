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
package com.dianping.cat.message.storage.internals;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.LinkedHashMap;
import java.util.Map;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.ByteBufAllocator;
import io.netty.buffer.ByteBufInputStream;
import io.netty.buffer.ByteBufOutputStream;
import io.netty.buffer.Unpooled;
import io.netty.buffer.UnpooledByteBufAllocator;
import com.dianping.cat.message.storage.Block;
import org.xerial.snappy.SnappyInputStream;
import org.xerial.snappy.SnappyOutputStream;

import com.dianping.cat.Cat;
import com.dianping.cat.message.tree.MessageId;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultBlock implements Block {

	private static final int MAX_SIZE = 256 * 1024;

	private String domain;

	private int hour;

	private ByteBuf data;

	private int offset;

	private Map<MessageId, Integer> offsets = new LinkedHashMap<MessageId, Integer>();

	private volatile OutputStream out;

	private volatile boolean isFlush;

	public DefaultBlock(MessageId id, int offset, byte[] data) {
		offsets.put(id, offset);
		this.data = data == null ? null : Unpooled.wrappedBuffer(data);
	}

	public DefaultBlock(String domain, int hour) {
		this.domain = domain;
		this.hour = hour;
		data = Unpooled.buffer(8 * 1024);
		out = createOutputSteam(data);
	}

	@Override
	public void clear() {
		data = null;
		offsets.clear();
	}

	private InputStream createInputSteam(ByteBuf buf) {
		ByteBufInputStream os = new ByteBufInputStream(buf);
		InputStream in = null;

		try {
			in = new SnappyInputStream(os);
		} catch (IOException e) {
			log.warn("DefaultBlock.createInputSteam failed.", e);
		}
		return in;
	}

	private OutputStream createOutputSteam(ByteBuf buf) {
		ByteBufOutputStream os = new ByteBufOutputStream(buf);

		return new SnappyOutputStream(os);
	}

	@Override
	public ByteBuf find(MessageId id) {
		Integer offset = offsets.get(id);

		if (offset != null) {
			isFlush = true;

			finish();

			ByteBuf copyData = Unpooled.copiedBuffer(data);
			DataInputStream in = new DataInputStream(createInputSteam(copyData));

			try {
				in.skip(offset);
				int length = in.readInt();
				byte[] result = new byte[length];

				in.readFully(result);

				ByteBuf buf = ByteBufAllocator.DEFAULT.buffer(4 + result.length);

				buf.writeInt(result.length);
				buf.writeBytes(result);

				return buf;
			} catch (IOException e) {
				log.warn("DefaultBlock.find failed.", e);
				Cat.logError(e);
			} finally {
				try {
					in.close();
				} catch (Exception e) {
					log.warn("Failed to close a resource in DefaultBlock.", e);
				}
			}
		}

		return null;
	}

	@Override
	public synchronized void finish() {
		try {
			if (out != null) {
				synchronized (out) {
					out.flush();
					out.close();
					out = null;
				}
			}
		} catch (Exception e) {
			log.warn("DefaultBlock.finish failed.", e);
			Cat.logError(e);
		}
	}

	@Override
	public ByteBuf getData() throws IOException {
		return data;
	}

	@Override
	public String getDomain() {
		return domain;
	}

	@Override
	public int getHour() {
		return hour;
	}

	@Override
	public Map<MessageId, Integer> getOffsets() {
		return offsets;
	}

	@Override
	public boolean isFull() {
		return offset >= MAX_SIZE || isFlush;
	}

	@Override
	public void pack(MessageId id, ByteBuf buf) throws IOException {
		synchronized (out) {
			int len = buf.readableBytes();

			buf.readBytes(out, len);
			offsets.put(id, offset);
			offset += len;
		}
	}

	@Override
	public ByteBuf unpack(MessageId id) throws IOException {
		ByteBuf buf;

		if (this.data == null) {
			return null;
		}

		InputStream snappyIn = createInputSteam(this.data);
		Integer offset = offsets.get(id);

		if (snappyIn == null || offset == null) {
			return null;
		}

		DataInputStream in = new DataInputStream(snappyIn);

		in.skip(offset);

		int len = in.readInt();

		if (len < 0) {
			return null;
		}

		byte[] data = new byte[len];

		in.readFully(data);
		in.close();

		buf = UnpooledByteBufAllocator.DEFAULT.buffer(4 + data.length);
		buf.writeInt(data.length);
		buf.writeBytes(data);

		return buf;
	}
}
