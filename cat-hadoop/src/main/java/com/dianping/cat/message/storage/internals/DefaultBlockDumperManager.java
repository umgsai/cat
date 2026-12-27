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

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.dianping.cat.message.storage.BlockDumper;
import com.dianping.cat.message.storage.BlockDumperFactory;
import com.dianping.cat.message.storage.BlockDumperManager;

public class DefaultBlockDumperManager implements BlockDumperManager {
	private static final Logger LOGGER = LoggerFactory.getLogger(DefaultBlockDumperManager.class);

	private BlockDumperFactory m_blockDumperFactory;

	private Map<Integer, BlockDumper> m_map = new LinkedHashMap<Integer, BlockDumper>();

	@Override
	public void close(int hour) {
		BlockDumper dumper = m_map.remove(hour);

		if (dumper != null) {
			try {
				dumper.awaitTermination();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}

	@Override
	public BlockDumper findOrCreate(int hour) {
		BlockDumper dumper = m_map.get(hour);

		if (dumper == null) {
			synchronized (this) {
				dumper = m_map.get(hour);

				if (dumper == null) {
					SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

					dumper = createDumper(hour);

					m_map.put(hour, dumper);
						LOGGER.info("Created block dumper, hour={}, startTime={}.", hour,
								sdf.format(new Date(TimeUnit.HOURS.toMillis(hour))));
				}
			}
		}

		return dumper;
	}

	private BlockDumper createDumper(int hour) {
		if (m_blockDumperFactory == null) {
			throw new IllegalStateException("BlockDumperFactory is required.");
		}
		return m_blockDumperFactory.createBlockDumper(hour);
	}

	public void setBlockDumperFactory(BlockDumperFactory blockDumperFactory) {
		m_blockDumperFactory = blockDumperFactory;
	}
}
