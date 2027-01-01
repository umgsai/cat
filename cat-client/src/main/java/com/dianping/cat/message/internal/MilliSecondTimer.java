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
package com.dianping.cat.message.internal;

import java.util.concurrent.locks.LockSupport;

/**
	* This timer provides milli-second precise system time.
	*/
public class MilliSecondTimer {
	private static long baseTime;

	private static long startNanoTime;

	private static boolean windows = false;

	public static long currentTimeMillis() {
		if (windows) {
			if (baseTime == 0) {
				initialize();
			}

			long elipsed = (long) ((System.nanoTime() - startNanoTime) / 1e6);

			return baseTime + elipsed;
		} else {
			return System.currentTimeMillis();
		}
	}

	public static void initialize() {
		String os = System.getProperty("os.name");

		if (os.startsWith("Windows")) {
			windows = true;
			baseTime = System.currentTimeMillis();

			while (true) {
				LockSupport.parkNanos(100000); // 0.1 ms

				long millis = System.currentTimeMillis();

				if (millis != baseTime) {
					baseTime = millis;
					startNanoTime = System.nanoTime();
					break;
				}
			}
		} else {
			baseTime = System.currentTimeMillis();
			startNanoTime = System.nanoTime();
		}
	}
}
