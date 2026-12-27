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
package com.dianping.cat.status;

import java.util.concurrent.atomic.LongAdder;

// Component
public class DefaultMessageStatistics implements MessageStatistics {
	private final LongAdder m_produced = new LongAdder();

	private final LongAdder m_overflowed = new LongAdder();

	private final LongAdder m_bytes = new LongAdder();

	@Override
	public long getBytes() {
		return m_bytes.sum();
	}

	@Override
	public long getOverflowed() {
		return m_overflowed.sum();
	}

	@Override
	public long getProduced() {
		return m_produced.sum();
	}

	@Override
	public void onBytes(int bytes) {
		m_bytes.add(bytes);
		m_produced.increment();
	}

	@Override
	public void onOverflowed() {
		m_overflowed.increment();
	}
}
