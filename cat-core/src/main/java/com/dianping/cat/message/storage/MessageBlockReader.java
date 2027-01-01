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

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.File;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.zip.GZIPInputStream;

import com.dianping.cat.helper.FileNameHelper;
import org.xerial.snappy.SnappyInputStream;

import com.dianping.cat.Cat;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MessageBlockReader {
	private RandomAccessFile indexFile;

	private RandomAccessFile dataFile;

	public MessageBlockReader(File dataFile) throws IOException {
		String idxPath= FileNameHelper.getIdxNameByDataFile(dataFile.getAbsolutePath());
		File indexFile = new File(idxPath);

		this.indexFile = new RandomAccessFile(indexFile, "r");
		this.dataFile = new RandomAccessFile(dataFile, "r");
	}

	public void close() throws IOException {
		synchronized (indexFile) {
			indexFile.close();
			dataFile.close();
		}
	}

	private DataInputStream createDataInputStream(byte[] buf) {
		DataInputStream in = null;

		try {
			in = new DataInputStream(new SnappyInputStream(new ByteArrayInputStream(buf)));
		} catch (IOException e) {
			log.warn("MessageBlockReader.createDataInputStream failed.", e);
			try {
				in = new DataInputStream(new GZIPInputStream(new ByteArrayInputStream(buf)));
			} catch (IOException ioe) {
				log.warn("Unable to decompress message block, size={}.", buf == null ? 0 : buf.length, ioe);
				Cat.logError(ioe);
			}
		}
		return in;
	}

	public byte[] readMessage(int index) throws IOException {
		int blockAddress = 0;
		int blockOffset = 0;

		indexFile.seek(index * 6L);
		blockAddress = indexFile.readInt();
		blockOffset = indexFile.readShort() & 0xFFFF;

		dataFile.seek(blockAddress);
		byte[] buf = new byte[dataFile.readInt()];
		dataFile.readFully(buf);

		DataInputStream in = createDataInputStream(buf);

		if (in != null) {
			try {
				in.skip(blockOffset);
				int len = in.readInt();

				byte[] data = new byte[len];

				in.readFully(data);
				return data;
			} finally {
				try {
					in.close();
				} catch (Exception e) {
					log.warn("Failed to close a resource in MessageBlockReader.", e);
				}
			}
		} else {
			return null;
		}
	}
}
