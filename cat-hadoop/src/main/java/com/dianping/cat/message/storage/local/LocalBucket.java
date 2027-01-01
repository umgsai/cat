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
package com.dianping.cat.message.storage.local;

import java.io.BufferedOutputStream;
import java.io.DataOutputStream;
import java.io.EOFException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicInteger;

import io.netty.buffer.ByteBuf;
import com.dianping.cat.message.storage.Bucket;
import com.dianping.cat.message.storage.FileType;
import com.dianping.cat.message.storage.PathBuilder;
import com.dianping.cat.message.storage.internals.ByteBufCache;
import com.dianping.cat.message.storage.internals.DefaultBlock;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.tree.MessageId;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalBucket implements Bucket {

	private PathBuilder builder;

	@Setter
	private ByteBufCache bufCache;

	@Setter
	private ServerConfigManager config;

	private DataHelper data = new DataHelper();

	private IndexHelper index = new IndexHelper();

	private boolean nioEnabled = true;

	private boolean writeMode;

	private AtomicInteger count = new AtomicInteger();

	@Override
	public synchronized void close() {
		if (index.isOpen()) {
			data.close();

			if (writeMode) {
				index.flushAndClose();
			} else {
				index.close();
			}
		}
	}

	@Override
	public void flush() {
		try {
			data.out.flush();
		} catch (Exception e) {
			log.warn("LocalBucket.flush failed.", e);
			Cat.logError(e);
		}
	}

	@Override
	public ByteBuf get(MessageId id) throws IOException {
		long address = index.read(id);

		if (address <= 0) {
			return null;
		} else {
			int segmentOffset = (int) (address & 0xFFFFFFL);
			long dataOffset = address >> 24;
			byte[] data = this.data.read(dataOffset);

			if (data != null) {
				DefaultBlock block = new DefaultBlock(id, segmentOffset, data);

				return block.unpack(id);
			} else {
				return null;
			}
		}
	}

	@Override
	public boolean initialize(String domain, String ip, int hour, boolean writeMode) throws IOException {
		nioEnabled = config.getStroargeNioEnable();
		long timestamp = hour * 3600 * 1000L;
		Date startTime = new Date(timestamp);
		File indexPath = new File(builder.getPath(domain, startTime, ip, FileType.INDEX));
		File dataPath = new File(builder.getPath(domain, startTime, ip, FileType.DATA));

		this.writeMode = writeMode;
		index.init(indexPath);
		data.init(dataPath);
		return true;
	}

	@Override
	public synchronized void puts(ByteBuf data, Map<MessageId, Integer> mappings) throws IOException {
		long dataOffset = this.data.getDataOffset();

		this.data.write(data);

		for (Map.Entry<MessageId, Integer> e : mappings.entrySet()) {
			MessageId id = e.getKey();
			int offset = e.getValue();

			index.write(id, dataOffset, offset);
		}
	}

	public void setPathBuilder(PathBuilder builder) {
		this.builder = builder;
	}

	@Override
	public String toString() {
		return String.format("%s[%s]", getClass().getSimpleName(), data.getPath());
	}

	private class DataHelper {
		@Getter(AccessLevel.PRIVATE)
		private File path;

		private RandomAccessFile file;

		private long offset;

		private DataOutputStream out;

		private void close() {
			try {
				if (out != null) {
					out.close();
				}
			} catch (IOException e) {
				log.warn("Failed to close a resource in DataHelper.", e);
				Cat.logError(e);
			}

			try {
				file.close();
			} catch (IOException e) {
				log.warn("Failed to close a resource in DataHelper.", e);
				Cat.logError(e);
			}

			file = null;
		}

		private long getDataOffset() {
			return offset;
		}

		private void init(File dataPath) throws IOException {
			path = dataPath;
			path.getParentFile().mkdirs();

			file = new RandomAccessFile(path, "rw"); // read-write
			offset = path.length();
			out = new DataOutputStream(new BufferedOutputStream(new FileOutputStream(path, true), (int) SEGMENT_SIZE));

			if (offset == 0) {
				out.writeInt(-1);
				offset += 4;
			}
		}

		private byte[] read(long dataOffset) throws IOException {
			if (dataOffset < offset) {
				file.seek(dataOffset);

				int len = file.readInt();

				if (len > 0) {
					byte[] data = new byte[len];

					file.readFully(data);

					return data;
				}
			}
			return null;
		}

		private void write(ByteBuf data) throws IOException {
			int len = data.readableBytes();

			out.writeInt(len);
			data.readBytes(out, len);
			offset += len + 4;
		}
	}

	private class IndexHelper {

		private RandomAccessFile file;

		private File path;

		private FileChannel indexChannel;

		private Header header = new Header();

		private Map<String, SegmentCache> caches = new LinkedHashMap<String, SegmentCache>();

		private void close() {
			try {
				indexChannel.close();
				file.close();
			} catch (IOException e) {
				log.warn("Failed to close a resource in IndexHelper.", e);
				Cat.logError(e);
			}
			file = null;
			caches.clear();
		}

		private void flushAndClose() {
			try {
				header.segment.flushAndClose();

				for (SegmentCache cache : caches.values()) {
					cache.flushAndClose();
				}
			} catch (IOException e) {
				log.warn("IndexHelper.flushAndClose failed.", e);
				Cat.logError(e);
			}

			if (nioEnabled) {
				try {
					indexChannel.force(false);
					indexChannel.close();
				} catch (IOException e) {
					log.warn("IndexHelper.flushAndClose failed.", e);
					Cat.logError(e);
				}
			}

			try {
				file.close();
			} catch (IOException e) {
				log.warn("Failed to close a resource in IndexHelper.", e);
				Cat.logError(e);
			}

			file = null;
			caches.clear();
		}

		private Segment getSegment(String ip, long id) throws IOException {
			SegmentCache cache = caches.get(ip);

			if (cache == null) {
				cache = new SegmentCache();
				caches.put(ip, cache);
			}

			return cache.findOrCreateNextSegment(id);
		}

		private void init(File indexPath) throws IOException {
			path = indexPath;
			path.getParentFile().mkdirs();

			// read-write without meta sync
			file = new RandomAccessFile(path, "rw");
			indexChannel = file.getChannel();

			long size = file.length();
			int totalHeaders = (int) Math.ceil((size * 1.0 / (((long) ENTRY_PER_SEGMENT) * SEGMENT_SIZE)));

			if (totalHeaders == 0) {
				totalHeaders = 1;
			}

			for (int i = 0; i < totalHeaders; i++) {
				header.load(i);
			}
		}

		private boolean isOpen() {
			return file != null;
		}

		private long read(MessageId id) throws IOException {
			int index = id.getIndex();
			long position = header.getOffset(id.getIpAddressValue(), index, false);

			int segmentId = (int) (position / SEGMENT_SIZE);
			int offset = (int) (position % SEGMENT_SIZE);
			Segment segment = getSegment(id.getIpAddressInHex(), segmentId);

			if (segment != null) {
				try {
					return segment.readLong(offset);
				} catch (EOFException e) {
					log.warn("End of input in IndexHelper.read.", e);
				}
			} else if (position > 0) {
				file.seek(position);

				return file.readLong();
			}

			return -1;
		}

		private void write(MessageId id, long blockAddress, int blockOffset) throws IOException {
			long position = header.getOffset(id.getIpAddressValue(), id.getIndex(), true);
			long address = position / SEGMENT_SIZE;
			int offset = (int) (position % SEGMENT_SIZE);
			Segment segment = getSegment(id.getIpAddressInHex(), address);
			long value = (blockAddress << 24) + blockOffset;

			if (segment != null) {
				segment.writeLong(offset, value);
			} else {
				if (count.incrementAndGet() % 1000 == 0) {
					Cat.logEvent("AbnormalBlock", id.getDomain());
				}
				if (nioEnabled) {
					indexChannel.position(position);

					ByteBuffer buf = ByteBuffer.allocate(8);
					buf.putLong(value);
					buf.flip();
					indexChannel.write(buf);
				} else {
					file.seek(position);
					file.writeLong(value);
				}
			}
		}

		private class Header {
			private Map<Integer, Map<Integer, Integer>> table = new LinkedHashMap<Integer, Map<Integer, Integer>>();

			private int nextSegment;

			private Segment segment;

			private int offset;

			private Integer findSegment(int ip, int index, boolean createIfNotExists) throws IOException {
				Map<Integer, Integer> map = table.get(ip);

				if (map == null && createIfNotExists) {
					map = new HashMap<Integer, Integer>();
					table.put(ip, map);
				}

				Integer segmentId = map == null ? null : map.get(index);

				if (segmentId == null && createIfNotExists) {
					long value = (((long) ip) << 32) + index;

					segmentId = nextSegment;
					map.put(index, segmentId);

					segment.writeLong(offset, value);
					offset += 8;

					nextSegment++;

					if (nextSegment % (ENTRY_PER_SEGMENT) == 0) {
						// last segment is full, create new one
						segment.flushAndClose();
						segment = new Segment(indexChannel, ((long) nextSegment) * SEGMENT_SIZE);

						nextSegment++; // skip self head data
						segment.writeLong(0, -1); // write magic code
						offset = 8;
					}
				}

				return segmentId;
			}

			private long getOffset(int ip, int seq, boolean createIfNotExists) throws IOException {
				int segmentIndex = seq / MESSAGE_PER_SEGMENT;
				int segmentOffset = (seq % MESSAGE_PER_SEGMENT) * BYTE_PER_MESSAGE;
				Integer segmentId = findSegment(ip, segmentIndex, createIfNotExists);

				if (segmentId != null) {
					return ((long) segmentId) * SEGMENT_SIZE + segmentOffset;
				} else {
					return -1;
				}
			}

			private void load(int headBlockIndex) throws IOException {
				Segment segment = new Segment(indexChannel, ((long) headBlockIndex) * ENTRY_PER_SEGMENT * SEGMENT_SIZE);
				long magicCode = segment.readLong();

				if (magicCode == 0) {
					segment.writeLong(0, -1);
				} else if (magicCode != -1) {
					throw new IOException("Invalid index file: " + path);
				}

				this.segment = segment;
				nextSegment = 1 + ENTRY_PER_SEGMENT * headBlockIndex;
				offset = 8;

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

						offset += 8;
					} else {
						break;
					}
				}
			}
		}

		private class Segment {
			private FileChannel segmentChannel;

			private long address;

			private ByteBuffer buf;

			private Segment(FileChannel channel, long address) throws IOException {
				segmentChannel = channel;
				this.address = address;

				buf = bufCache.get();
				buf.mark();
				segmentChannel.read(buf, address);
				buf.reset();
			}

			private synchronized void flushAndClose() throws IOException {
				if (buf != null) {
					int pos = buf.position();

					buf.position(0);
					segmentChannel.write(buf, address);
					buf.position(pos);
					bufCache.put(buf);
					buf = null;
				} else {
					Cat.logEvent("CloseBucket", "Duplicate:" + path.getAbsolutePath());
				}
			}

			private int readInt() throws IOException {
				return buf.getInt();
			}

			private long readLong() throws IOException {
				return buf.getLong();
			}

			private long readLong(int offset) throws IOException {
				return buf.getLong(offset);
			}

			@Override
			public String toString() {
				return String.format("%s[address=%s]", getClass().getSimpleName(), address);
			}

			private void writeLong(int offset, long value) throws IOException {
				buf.putLong(offset, value);
			}
		}

		private class SegmentCache {
			private final static int CACHE_SIZE = 2;

			private long maxSegmentId;

			private Map<Long, Segment> latestSegments = new LinkedHashMap<Long, Segment>();

			private synchronized void flushAndClose() throws IOException {
				for (Segment segment : latestSegments.values()) {
					segment.flushAndClose();
				}
				latestSegments.clear();
			}

			private Segment findOrCreateNextSegment(long segmentId) throws IOException {
				Segment segment = latestSegments.get(segmentId);

				if (segment == null) {
					if (segmentId > maxSegmentId) {
						if (latestSegments.size() >= CACHE_SIZE) {
							removeOldSegment();
						}

						segment = new Segment(indexChannel, segmentId * SEGMENT_SIZE);

						latestSegments.put(segmentId, segment);
						maxSegmentId = segmentId;
					}
				}

				return segment;
			}

			private void removeOldSegment() throws IOException {
				Entry<Long, Segment> first = latestSegments.entrySet().iterator().next();
				Segment segment = latestSegments.remove(first.getKey());

				segment.flushAndClose();
			}
		}
	}

}
