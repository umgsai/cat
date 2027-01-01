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
package com.dianping.cat.report;

import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.FileReader;
import java.io.IOException;
import java.io.OutputStream;
import java.io.RandomAccessFile;
import java.util.Collection;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.locks.ReentrantLock;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.PathBuilder;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class LocalReportBucket implements ReportBucket {
	@Setter
	private PathBuilder pathBuilder;

	@Setter
	private ServerConfigManager configManager;

	private File baseDir = new File("target/bucket/report");

	// key => offset of record
	private Map<String, Long> idToOffsets = new HashMap<String, Long>();

	// tag => list of ids
	private Map<String, List<String>> tagToIds = new HashMap<String, List<String>>();

	private ReentrantLock readLock;

	private RandomAccessFile readDataFile;

	private ReentrantLock writeLock;

	private long writeDataFileLength;

	private OutputStream writeDataFile;

	private OutputStream writeIndexFile;

	private String logicalPath;

	@Override
	public void close() throws IOException {
		writeLock.lock();

		try {
			idToOffsets.clear();
			tagToIds.clear();
			writeDataFile.close();
			writeIndexFile.close();
			readDataFile.close();
		} finally {
			writeLock.unlock();
		}
	}

	@Override
	public String findById(String id) throws IOException {
		Long offset = idToOffsets.get(id);

		if (offset != null) {
			readLock.lock();

			try {
				readDataFile.seek(offset);

				int num = Integer.parseInt(readDataFile.readLine());
				byte[] bytes = new byte[num];

				readDataFile.readFully(bytes);

				return new String(bytes, "utf-8");
			} catch (Exception e) {
				log.error("Error when reading report bucket file, file={}.", readDataFile, e);
			} finally {
				readLock.unlock();
			}
		}

		return null;
	}

	@Override
	public void flush() throws IOException {
		writeLock.lock();

		try {
			writeDataFile.flush();
			writeIndexFile.flush();
		} finally {
			writeLock.unlock();
		}
	}

	public File getBaseDir() {
		return baseDir;
	}

	@Override
	public Collection<String> getIds() {
		return idToOffsets.keySet();
	}

	public String getLogicalPath() {
		return logicalPath;
	}

	@Override
	public void initialize(String name, Date timestamp, int index) throws IOException {
		baseDir = new File(Cat.getCatHome(), "bucket/report");
		writeLock = new ReentrantLock();
		readLock = new ReentrantLock();

		String logicalPath = pathBuilder.getReportPath(name, timestamp, index);

		File dataFile = new File(baseDir, logicalPath);
		File indexFile = new File(baseDir, logicalPath + ".idx");

		if (indexFile.exists()) {
			loadIndexes(indexFile);
		}

		final File dir = dataFile.getParentFile();

		if (!dir.exists() && !dir.mkdirs()) {
			throw new IOException(String.format("Fail to create directory(%s)!", dir));
		}

		this.logicalPath = logicalPath;
		writeDataFile = new BufferedOutputStream(new FileOutputStream(dataFile, true), 8192);
		writeIndexFile = new BufferedOutputStream(new FileOutputStream(indexFile, true), 8192);
		writeDataFileLength = dataFile.length();
		readDataFile = new RandomAccessFile(dataFile, "r");
	}

	protected void loadIndexes(File indexFile) throws IOException {
		BufferedReader reader = null;
		writeLock.lock();
		try {
			reader = new BufferedReader(new FileReader(indexFile));

			while (true) {
				String line = reader.readLine();

				if (line == null) { // EOF
					break;
				}

				String[] parts = line.split("\t");

				if (parts.length >= 2) {
					String id = parts[0];
					String offset = parts[1];

					try {
						idToOffsets.put(id, Long.parseLong(offset));
					} catch (NumberFormatException e) {
						log.warn("LocalReportBucket.loadIndexes failed.", e);
					}
				}
			}
		} finally {
			writeLock.unlock();
			if (reader != null) {
				reader.close();
			}
		}
	}

	@Override
	public boolean storeById(String id, String report) throws IOException {
		byte[] content = report.getBytes("utf-8");
		int length = content.length;
		byte[] num = String.valueOf(length).getBytes("utf-8");

		writeLock.lock();

		try {
			writeDataFile.write(num);
			writeDataFile.write('\n');
			writeDataFile.write(content);
			writeDataFile.write('\n');
			writeDataFile.flush();

			long offset = writeDataFileLength;
			String line = id + '\t' + offset + '\n';
			byte[] data = line.getBytes("utf-8");

			writeDataFileLength += num.length + 1 + length + 1;
			writeIndexFile.write(data);
			writeIndexFile.flush();
			idToOffsets.put(id, offset);
			return true;
		} finally {
			writeLock.unlock();
		}
	}

}
