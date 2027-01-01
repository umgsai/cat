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
package com.dianping.cat.message.context;

import java.io.File;
import java.io.RandomAccessFile;
import java.nio.MappedByteBuffer;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.FileChannel.MapMode;
import java.nio.channels.FileLock;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

import com.dianping.cat.Cat;
import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.NetworkInterfaceManager;
import com.dianping.cat.support.Splitters;

import lombok.extern.slf4j.Slf4j;

// Component
@Slf4j
public class MessageIdFactory implements Initializable {
	public static final long HOUR = 3600 * 1000L;

	private File baseDir;

	private String ipAddress;

	private AtomicBoolean initialized = new AtomicBoolean();

	// builder for current domain
	private Builder builder;

	private Map<String, Builder> builders = new HashMap<String, Builder>();

	public void close() {
		if (initialized.get()) {
			for (Builder builder : builders.values()) {
				builder.close();
			}
		}
	}

	private Builder findOrCreateBuilder(String domain) {
		if (domain == null) {
			return this.builder;
		}

		Builder builder = builders.get(domain);

		if (builder == null) {
			synchronized (builders) {
				builder = builders.get(domain);

				if (builder == null) {
					builder = new Builder(domain);
					builders.put(domain, builder);
				}
			}
		}

		return builder;
	}

	protected int getBatchSize() {
		return 100;
	}

	protected long getHour() {
		long timestamp = System.currentTimeMillis();

		return timestamp / HOUR;
	}

	protected String getIpAddress() {
		if (ipAddress == null) {
			String ip = NetworkInterfaceManager.INSTANCE.getLocalHostAddress();
			List<String> items = Splitters.by('.').noEmptyItem().split(ip);

			if (items.size() == 4) {
				byte[] bytes = new byte[4];

				for (int i = 0; i < 4; i++) {
					bytes[i] = (byte) Integer.parseInt(items.get(i));
				}

				StringBuilder sb = new StringBuilder(bytes.length / 2);

				for (byte b : bytes) {
					sb.append(Integer.toHexString((b >> 4) & 0x0F));
					sb.append(Integer.toHexString(b & 0x0F));
				}

				ipAddress = sb.toString();
			} else {
				log.error("Unrecognized IP: {}. Use loopback IP for CAT message id.", ip);

				ipAddress = "7f000001";
			}
		}

		return ipAddress;
	}

	public String getNextId() {
		return getNextId(null);
	}

	public String getNextId(String domain) {
		if (initialized.get()) {
			Builder builder = findOrCreateBuilder(domain);

			if (builder != null) {
				return builder.buildNextId();
			} else {
				return "";
			}
		} else {
			throw new IllegalStateException("Please call MessageIdFactory.initialize(String) first!");
		}
	}

	void initialize(File baseDir, String domain) {
		this.baseDir = baseDir;
		this.baseDir.mkdirs();
		builder = findOrCreateBuilder(domain);
		initialized.set(true);

		Runtime.getRuntime().addShutdownHook(new Thread() {
			@Override
			public void run() {
				close();
			}
		});
	}

	public void initialize(String domain) {
		initialize(new File(Cat.getCatHome(), "mark"), domain);
	}

	class Builder {
		private String domain;

		private AtomicLong lastHour = new AtomicLong();

		private AtomicInteger batchStart;

		private AtomicInteger batchOffset;

		private RandomAccessFile markFile;

		private MappedByteBuffer byteBuffer;

		public Builder(String domain) {
			File file = new File(baseDir, domain + ".mark");

			this.domain = domain;
			batchStart = new AtomicInteger();
			batchOffset = new AtomicInteger();

			try {
				markFile = new RandomAccessFile(file, "rw");
				byteBuffer = markFile.getChannel().map(MapMode.READ_WRITE, 0, 20);
			} catch (Throwable e) {
				log.warn("Failed to initialize Builder.", e);
				throw new IllegalStateException(String.format("Unable to access mark file(%s)!", file), e);
			}
		}

		public String buildNextId() {
			StringBuilder sb = new StringBuilder(domain.length() + 32);
			long hour = getHour();

			sb.append(domain);
			sb.append('-');
			sb.append(getIpAddress());
			sb.append('-');
			sb.append(hour);
			sb.append('-');
			sb.append(getIndex(hour));

			return sb.toString();
		}

		public void close() {
			try {
				markFile.close();
			} catch (Exception e) {
				log.warn("Failed to close a resource in Builder.", e);
			}
		}

		private synchronized int getIndex(long hour) {
			int offset = batchOffset.incrementAndGet();

			if (this.lastHour.get() != hour || offset >= getBatchSize()) {
				FileLock lock = null;

				try {
					// lock could be null in case of CAT is stopping in progress
					lock = lock();

					int limit = byteBuffer.limit();
					long lastHour = limit >= 12 ? byteBuffer.getLong(4) : 0;

					if (lastHour == hour) { // same hour
						int start = limit >= 4 ? byteBuffer.getInt(0) : 0;

						batchStart.set(start);
					} else {
						batchStart.set(0);
					}

					offset = 0;
					this.lastHour.set(hour);
					batchOffset.set(0);
					byteBuffer.putInt(0, batchStart.get() + getBatchSize());
					byteBuffer.putLong(4, hour);

					if (lock != null) {
						markFile.getChannel().force(false);
					}
				} catch (InterruptedException e) {
					log.warn("Builder.getIndex interrupted.", e);
				} catch (Throwable e) {
					log.error("Unable to update CAT message id mark file for domain({}).", domain, e);
				} finally {
					if (lock != null) {
						try {
							lock.release();
						} catch (Exception e) {
							log.warn("Builder.getIndex failed.", e);
						}
					}
				}
			}

			return batchStart.get() + offset;
		}

		private FileLock lock() throws InterruptedException {
			FileLock lock = null;

			while (lock == null) {
				try {
					lock = markFile.getChannel().tryLock();
				} catch (ClosedChannelException e) {
					log.warn("Builder.lock failed.", e);
					return null;
				} catch (Exception e) {
					log.warn("Unable to lock CAT message id mark file for domain({}).", domain, e);
					return null;
				}

				if (lock == null) {
					TimeUnit.MILLISECONDS.sleep(1);
				}
			}

			return lock;
		}
	}

	@Override
	public void initialize(ComponentContext ctx) {
		ConfigureManager configureManager = ctx.lookup(ConfigureManager.class);

		initialize(configureManager.getDomain());
	}
}
