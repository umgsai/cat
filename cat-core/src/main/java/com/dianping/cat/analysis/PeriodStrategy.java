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
package com.dianping.cat.analysis;

public class PeriodStrategy {
	private long duration;

	private long extraTime;

	private long aheadTime;

	private long lastStartTime;

	private long lastEndTime;

	public PeriodStrategy(long duration, long extraTime, long aheadTime) {
		this.duration = duration;
		this.extraTime = extraTime;
		this.aheadTime = aheadTime;
		lastStartTime = -1;
		lastEndTime = 0;
	}

	public long getDuration() {
		return duration;
	}

	public long next(long now) {
		long startTime = now - now % duration;

		// for current period
		if (startTime > lastStartTime) {
			lastStartTime = startTime;
			return startTime;
		}

		// prepare next period ahead
		if (now - lastStartTime >= duration - aheadTime) {
			lastStartTime = startTime + duration;
			return startTime + duration;
		}

		// last period is over
		if (now - this.lastEndTime >= duration + extraTime) {
			long lastEndTime = this.lastEndTime;
			this.lastEndTime = startTime;
			return -lastEndTime;
		}

		return 0;
	}
}