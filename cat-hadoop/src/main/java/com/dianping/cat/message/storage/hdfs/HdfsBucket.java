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
import java.nio.ByteBuffer;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import io.netty.buffer.ByteBuf;
import org.apache.hadoop.fs.FSDataInputStream;
import org.apache.hadoop.fs.FileSystem;
import org.apache.hadoop.fs.Path;
import com.dianping.cat.message.storage.Bucket;
import com.dianping.cat.message.storage.FileType;
import com.dianping.cat.message.storage.PathBuilder;
import com.dianping.cat.message.storage.internals.DefaultBlock;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.tree.MessageId;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class HdfsBucket implements Bucket {
	public static final String ID = "hdfs";

	private static final int SEGMENT_SIZE = 32 * 1024;

	@Setter
	protected HdfsSystemManager fileSystemManager;

	@Setter
	private ServerConfigManager serverConfigManager;

	@Setter
	private PathBuilder pathBuilder;

	private DataHelper data = new DataHelper();

	private IndexHelper index = new IndexHelper();

	private long lastAccessTime;

	@Override
	public void close() {
		if (index.isOpen()) {
			index.close();
			data.close();
		}
	}

	public void flush() {
		throw new RuntimeException("unsupport operation");
	}

	@Override
	public ByteBuf get(MessageId id) throws IOException {
		lastAccessTime = System.currentTimeMillis();
		long address = index.read(id);

		if (address <= 0) {
			try {
				if (address == 0) {
					Cat.logEvent("IDNotFound",id.toString());
				}
			} catch (Exception e) {
				log.warn("HdfsBucket.get failed.", e);
			}
			return null;
		} else {
			int segmentOffset = (int) (address & 0xFFFFFFL);
			long dataOffset = address >> 24;
			byte[] data = this.data.read(dataOffset);
			DefaultBlock block = new DefaultBlock(id, segmentOffset, data);

			return block.unpack(id);
		}
	}

	public long getLastAccessTime() {
		return lastAccessTime;
	}

	public boolean initialize(String domain, String ip, int hour) throws IOException {
		long timestamp = hour * 3600 * 1000L;
		Date startTime = new Date(timestamp);
		FileSystem fs = fileSystemManager.getFileSystem();
		String dataPath = pathBuilder.getPath(domain, startTime, ip, FileType.DATA);
		String indexPath = pathBuilder.getPath(domain, startTime, ip, FileType.INDEX);

		final Path hdfsDataPath = new Path(dataPath);
		final Path hdfsIndexPath = new Path(indexPath);

		if (fs.exists(hdfsDataPath) && fs.exists(hdfsIndexPath)) {
			FSDataInputStream dataStream = fs.open(new Path(dataPath));
			FSDataInputStream indexStream = fs.open(new Path(indexPath));

			data.init(dataStream);
			index.init(indexStream);
			return true;
		} else {
			return false;
		}
	}

	@Override
	public void puts(ByteBuf data, Map<MessageId, Integer> mappings) throws IOException {
		throw new RuntimeException("unsupport operation");
	}

	@Override
	public boolean initialize(String domain, String ip, int hour, boolean writeMode) throws IOException {
		return initialize(domain, ip, hour);
	}

	private class DataHelper {

		private FSDataInputStream dataStream;

		public void close() {
			try {
				dataStream.close();
			} catch (IOException e) {
				log.warn("Failed to close a resource in DataHelper.", e);
				Cat.logError(e);
			}
		}

		public void init(FSDataInputStream dataStream) throws IOException {
			this.dataStream = dataStream;
		}

		public byte[] read(long dataOffset) throws IOException {
			dataStream.seek(dataOffset);

			int len = dataStream.readInt();
			byte[] data = new byte[len];

			dataStream.readFully(data);

			return data;
		}
	}

	private class IndexHelper {
		private static final int BYTE_PER_MESSAGE = 8;

		private static final int BYTE_PER_ENTRY = 8;

		private static final int MESSAGE_PER_SEGMENT = SEGMENT_SIZE / BYTE_PER_MESSAGE;

		private static final int ENTRY_PER_SEGMENT = SEGMENT_SIZE / BYTE_PER_ENTRY;

		private Header header = new Header();

		private FSDataInputStream indexStream;

		public void close() {
		}

		public void init(FSDataInputStream indexStream) throws IOException {
			this.indexStream = indexStream;
			int size = indexStream.available();
			int totalHeaders = (int) Math.ceil((size * 1.0 / (ENTRY_PER_SEGMENT * SEGMENT_SIZE)));

			if (totalHeaders == 0) {
				totalHeaders = 1;
			}

			for (int i = 0; i < totalHeaders; i++) {
				header.load(i);
			}
		}

		public boolean isOpen() {
			return indexStream != null;
		}

		public long read(MessageId id) throws IOException {
			int index = id.getIndex();
			long position = header.getOffset(id.getIpAddressValue(), index);

			if (position > 0) {
				indexStream.seek(position);

				long address = indexStream.readLong();

				return address;
			}
			return -1;
		}

		private class Header {
			private Map<Integer, Map<Integer, Integer>> table = new LinkedHashMap<Integer, Map<Integer, Integer>>();

			private int nextSegment;

			private Integer findSegment(int ip, int index) throws IOException {
				Map<Integer, Integer> map = table.get(ip);

				if (map != null) {
					return map.get(index);
				}
				return null;
			}

			public long getOffset(int ip, int seq) throws IOException {
				int segmentIndex = seq / MESSAGE_PER_SEGMENT;
				int segmentOffset = (seq % MESSAGE_PER_SEGMENT) * BYTE_PER_MESSAGE;
				Integer segmentId = findSegment(ip, segmentIndex);

				if (segmentId != null) {
					long offset = segmentId.intValue() * SEGMENT_SIZE + segmentOffset;

					return offset;
				} else {
					return -1;
				}
			}

			public void load(int headBlockIndex) throws IOException {
				Segment segment = new Segment(indexStream, headBlockIndex * ENTRY_PER_SEGMENT * SEGMENT_SIZE);
				long magicCode = segment.readLong();

				if (magicCode != -1) {
					throw new IOException("Invalid index file: " + indexStream);
				}

				nextSegment = 1 + ENTRY_PER_SEGMENT * headBlockIndex;

				int readerIndex = 1;

				while (readerIndex < ENTRY_PER_SEGMENT) {
					int ip = segment.readInt();
					int index = segment.readInt();

					readerIndex++;

					if (ip != 0) {
						Map<Integer, Integer> map = table.get(ip);

						if (map == null) {
							map = new HashMap<Integer, Integer>();
							table.put(ip, map);
						}

						Integer segmentNo = map.get(index);

						if (segmentNo == null) {
							segmentNo = nextSegment++;

							map.put(index, segmentNo);
						}
					} else {
						break;
					}
				}
			}
		}

		private class Segment {

			private long address;

			private ByteBuffer buf;

			private Segment(FSDataInputStream channel, long address) throws IOException {
				this.address = address;
				byte[] b = new byte[SEGMENT_SIZE];

				channel.readFully(b);
				buf = ByteBuffer.wrap(b);
			}

			public int readInt() throws IOException {
				return buf.getInt();
			}

			public long readLong() throws IOException {
				return buf.getLong();
			}

			@Override
			public String toString() {
				return String.format("%s[address=%s]", getClass().getSimpleName(), address);
			}
		}
	}

}
