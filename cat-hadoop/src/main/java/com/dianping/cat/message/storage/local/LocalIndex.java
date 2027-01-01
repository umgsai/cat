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

import java.io.EOFException;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.util.Date;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

import com.dianping.cat.message.storage.FileType;
import com.dianping.cat.message.storage.Index;
import com.dianping.cat.message.storage.PathBuilder;
import com.dianping.cat.message.storage.TokenMapping;
import com.dianping.cat.message.storage.TokenMappingManager;
import com.dianping.cat.message.storage.internals.ByteBufCache;

import com.dianping.cat.Cat;
import com.dianping.cat.message.Event;
import com.dianping.cat.message.tree.MessageId;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalIndex implements Index {
	private static final int SEGMENT_SIZE = 32 * 1024;

	@Setter
	private PathBuilder pathBuilder;

	private TokenMappingManager manager;

	@Setter
	private ByteBufCache bufCache;

	private TokenMapping mapping;

	private MessageIdCodec codec = new MessageIdCodec();

	private IndexHelper index = new IndexHelper();

	@Override
	public synchronized void close() {
		if (index.isOpen()) {
			index.close();
		}
	}

	@Override
	public synchronized MessageId find(MessageId id) throws IOException {
		long value = index.read(id);

		if (value != 0) {
			byte[] data = getBytes(value);

			return codec.decode(data, id.getHour());
		} else {
			return null;
		}
	}

	private byte[] getBytes(long data) {
		byte[] bytes = new byte[8];
		bytes[0] = (byte) (data & 0xff);
		bytes[1] = (byte) ((data >> 8) & 0xff);
		bytes[2] = (byte) ((data >> 16) & 0xff);
		bytes[3] = (byte) ((data >> 24) & 0xff);
		bytes[4] = (byte) ((data >> 32) & 0xff);
		bytes[5] = (byte) ((data >> 40) & 0xff);
		bytes[6] = (byte) ((data >> 48) & 0xff);
		bytes[7] = (byte) ((data >> 56) & 0xff);
		return bytes;
	}

	private long getLong(byte[] bytes) {
		return (0xffL & (long) bytes[0]) | (0xff00L & ((long) bytes[1] << 8)) | (0xff0000L & ((long) bytes[2] << 16))	| (
								0xff000000L & ((long) bytes[3] << 24)) | (0xff00000000L & ((long) bytes[4] << 32))	| (0xff0000000000L & (
								(long) bytes[5] << 40)) | (0xff000000000000L & ((long) bytes[6] << 48))	| (0xff00000000000000L & (
								(long) bytes[7] << 56));
	}

	@Override
	public void initialize(String domain, String ip, int hour) throws IOException {
		long timestamp = hour * 3600 * 1000L;
		Date startTime = new Date(timestamp);
		File indexPath = new File(pathBuilder.getPath(domain, startTime, ip, FileType.MAPPING));

		try {
			index.init(indexPath);
			mapping = manager.getTokenMapping(hour, ip);
		} catch (IOException | RuntimeException e) {
			log.warn("init failed in LocalIndex.initialize.", e);
			close();
			throw e;
		}
	}

	@Override
	public synchronized void map(MessageId from, MessageId to) throws IOException {
		byte[] data = codec.encode(to, from.getHour());

		index.write(from, getLong(data));
	}

	@Override
	public void maps(Map<MessageId, MessageId> maps) throws IOException {
		for (Entry<MessageId, MessageId> entry : maps.entrySet()) {
			map(entry.getKey(), entry.getValue());
		}
	}

	public void setTokenMappingManager(TokenMappingManager manager) {
		this.manager = manager;
	}

	private class IndexHelper {
		private static final int BYTE_PER_MESSAGE = 8;

		private static final int BYTE_PER_ENTRY = 8;

		private static final int MESSAGE_PER_SEGMENT = SEGMENT_SIZE / BYTE_PER_MESSAGE;

		private static final int ENTRY_PER_SEGMENT = SEGMENT_SIZE / BYTE_PER_ENTRY;

		private RandomAccessFile file;

		private File path;

		private FileChannel indexChannel;

		private Header header = new Header();

		private Map<String, SegmentCache> caches = new LinkedHashMap<String, SegmentCache>();

		private void close() {
			if (header.segment != null) {
				header.segment.flushAndClose();
			}
			for (SegmentCache cache : caches.values()) {
				cache.close();
			}

			try {
				indexChannel.force(false);
				indexChannel.close();
			} catch (IOException e) {
				log.warn("Failed to close a resource in IndexHelper.", e);
				Cat.logError(e);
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
			file = new RandomAccessFile(path, "rwd");
			indexChannel = file.getChannel();

			long size = file.length();
			int totalHeaders = (int) Math.ceil((size * 1.0 / (ENTRY_PER_SEGMENT * SEGMENT_SIZE)));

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
					long blockAddress = segment.readLong(offset);

					return blockAddress;
				} catch (EOFException e) {
					log.warn("End of input in IndexHelper.read.", e);
				}
			} else if (position > 0) {
				file.seek(position);

				long address = file.readLong();

				return address;
			}

			throw new RuntimeException("error when find message id:" + id.toString());
		}

		private void write(MessageId id, long value) throws IOException {
			long position = header.getOffset(id.getIpAddressValue(), id.getIndex(), true);
			long address = position / SEGMENT_SIZE;
			int offset = (int) (position % SEGMENT_SIZE);
			Segment segment = getSegment(id.getIpAddressInHex(), address);

			if (segment != null) {
				segment.writeLong(offset, value);
			} else {
				Cat.logEvent("Block", "Abnormal:" + id.getDomain(), Event.SUCCESS, null);
				indexChannel.position(position);

				ByteBuffer buf = ByteBuffer.allocate(8);
				buf.putLong(value);
				buf.flip();
				indexChannel.write(buf);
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
						segment.close();
						segment = new Segment(indexChannel, (long) nextSegment * SEGMENT_SIZE);

						nextSegment++; // skip self head data
						segment.writeLong(0, -1);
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
					long offset = segmentId.longValue() * SEGMENT_SIZE + segmentOffset;

					return offset;
				} else {
					return -1;
				}
			}

			private void load(int headBlockIndex) throws IOException {
				// Earlier headers have already been decoded into the table. Only the last one is writable.
				if (this.segment != null) {
					this.segment.recycle();
				}
				Segment segment = new Segment(indexChannel, (long) headBlockIndex * ENTRY_PER_SEGMENT * SEGMENT_SIZE);
				long magicCode = segment.readLong();

				if (magicCode == 0) {
					segment.writeLong(0, -1);
				} else if (magicCode != -1) {
					segment.recycle();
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
				try {
					segmentChannel.read(buf, address);
					buf.rewind();
				} catch (IOException e) {
					log.warn("Failed to initialize Segment.", e);
					recycle();
					throw e;
				}
			}

			private void close() throws IOException {
				if (buf != null) {
					try {
						buf.rewind();
						while (buf.hasRemaining()) {
							if (segmentChannel.write(buf, address + buf.position()) == 0) {
								throw new IOException("Unable to flush index segment: " + path);
							}
						}
					} finally {
						recycle();
					}
				}
			}

			private void flushAndClose() {
				try {
					close();
				} catch (IOException e) {
					log.warn("Failed to close a resource in Segment.", e);
					Cat.logError(e);
				}
			}

			private void recycle() {
				bufCache.put(buf);
				buf = null;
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

			public void close() {
				for (Segment segment : latestSegments.values()) {
					segment.flushAndClose();
				}
				latestSegments.clear();
			}

			public Segment findOrCreateNextSegment(long segmentId) throws IOException {
				Segment segment = latestSegments.get(segmentId);

				if (segment == null) {
					if (segmentId > maxSegmentId) {
						if (latestSegments.size() >= CACHE_SIZE) {
							removeOldSegment();
						}

						segment = new Segment(indexChannel, segmentId * SEGMENT_SIZE);

						latestSegments.put(segmentId, segment);
						maxSegmentId = segmentId;
					} else {
						int duration = (int) (maxSegmentId - segmentId);
						Cat.logEvent("OldSegment", String.valueOf(duration), Event.SUCCESS,
												String.valueOf(segmentId)	+ ",max:" + String.valueOf(maxSegmentId));
					}
				}

				return segment;
			}

			private void removeOldSegment() throws IOException {
				Entry<Long, Segment> first = latestSegments.entrySet().iterator().next();
				Segment segment = latestSegments.remove(first.getKey());

				segment.close();
			}
		}
	}

	/**
		* domain 15bits
		* ip     15bits
		* hour   2 bits
		* seq    32bits
		*/
	class MessageIdCodec {

		private int bytesToInt(byte[] src, int offset) {
			int value = (int) (((src[offset] & 0xFF) << 24) | ((src[offset + 1] & 0xFF) << 16)	| ((src[offset + 2] & 0xFF) << 8)
									| (src[offset + 3] & 0xFF));
			return value;
		}

		private MessageId decode(byte[] data, int currentHour) throws IOException {
			int value = bytesToInt(data, 0);
			int index = bytesToInt(data, 4);

			int s1 = (value >> 17) & 0x00007FFF;
			int s2 = (value >> 2) & 0x00007FFF;
			int s3 = value & 0x0003;
			String domain = mapping.find(s1);
			String ipAddressInHex = mapping.find(s2);
			int flag = (s3 >> 14) & 0x03;
			int hour = currentHour + (flag == 3 ? -1 : flag);

			return new MessageId(domain, ipAddressInHex, hour, index);
		}

		private byte[] encode(MessageId id, int currentHour) throws IOException {
			int domainIndex = mapping.map(id.getDomain());
			int ipIndex = mapping.map(id.getIpAddressInHex());
			int hour = id.getHour() - currentHour;
			int seq = id.getIndex();
			int value = (domainIndex << 17) + (ipIndex << 2) + (hour);

			return ByteBuffer.allocate(8).putInt(value).putInt(seq).array();
		}
	}

}
