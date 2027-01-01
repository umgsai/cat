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
package com.dianping.cat.statistic;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicLong;

public class ServerStatistic {
	private Map<Long, Statistic> statistics = new ConcurrentHashMap<Long, Statistic>(100);

	public synchronized Statistic findOrCreate(Long time) {
		Statistic state = statistics.get(time);

		if (state == null) {
			state = new Statistic();
			statistics.put(time, state);
		}
		return state;
	}

	public void remove(long time) {
		statistics.remove(time);
	}

	public static class Statistic {

		private long messageTotal;

		private long messageTotalLoss;

		private long messageSize;

		private long messageDump;

		private long messageDumpLoss;

		private ConcurrentMap<String, AtomicLong> messageTotals = new ConcurrentHashMap<String, AtomicLong>(256);

		private ConcurrentMap<String, AtomicLong> messageTotalLosses = new ConcurrentHashMap<String, AtomicLong>(256);

		private ConcurrentMap<String, AtomicLong> messageSizes = new ConcurrentHashMap<String, AtomicLong>(256);

		private double processDelaySum;

		private int processDelayCount;

		private long blockTotal;

		private long blockLoss;

		private long blockTime;

		private long pigeonTimeError;

		private long networkTimeError;

		public void addBlockLoss(long blockLoss) {
			this.blockLoss += blockLoss;
		}

		public void addBlockTime(long blockTime) {
			this.blockTime += blockTime;
		}

		public void addBlockTotal(long block) {
			blockTotal += block;
		}

		public void addMessageDump(long messageDump) {
			this.messageDump += messageDump;
		}

		public void addMessageDumpLoss(long messageDumpLoss) {
			this.messageDumpLoss += messageDumpLoss;
		}

		public void addMessageSize(String domain, int size) {
			messageSize += size;

			AtomicLong value = messageSizes.get(domain);

			if (value != null) {
				value.addAndGet(size);
			} else {
				messageSizes.put(domain, new AtomicLong(size));
			}
		}

		public void addMessageTotal(long messageTotal) {
			this.messageTotal += messageTotal;
		}

		public void addMessageTotal(String domain, long messageTotal) {
			AtomicLong value = messageTotals.get(domain);

			if (value != null) {
				value.addAndGet(messageTotal);
			} else {
				messageTotals.put(domain, new AtomicLong(messageTotal));
			}
		}

		public void addMessageTotalLoss(long messageTotalLoss) {
			this.messageTotalLoss += messageTotalLoss;
		}

		public void addMessageTotalLoss(String domain, long messageTotalLoss) {
			this.messageTotalLoss += messageTotalLoss;

			AtomicLong value = messageTotalLosses.get(domain);
			if (value != null) {
				value.addAndGet(messageTotalLoss);
			} else {
				messageTotalLosses.put(domain, new AtomicLong(messageTotalLoss));
			}
		}

		public void addNetworkTimeError(long networkTimeError) {
			this.networkTimeError += networkTimeError;
		}

		public void addPigeonTimeError(long pigeonTimeError) {
			this.pigeonTimeError += pigeonTimeError;
		}

		public void addProcessDelay(double processDelay) {
			processDelaySum += processDelay;
			processDelayCount++;
		}

		public double getAvgProcessDelay() {
			if (processDelayCount > 0) {
				return processDelaySum / processDelayCount;
			}
			return 0;
		}

		public long getBlockLoss() {
			return blockLoss;
		}

		public long getBlockTime() {
			return blockTime;
		}

		public long getBlockTotal() {
			return blockTotal;
		}

		public long getMessageDump() {
			return messageDump;
		}

		public long getMessageDumpLoss() {
			return messageDumpLoss;
		}

		public long getMessageSize() {
			return messageSize;
		}

		public Map<String, AtomicLong> getMessageSizes() {
			return messageSizes;
		}

		public long getMessageTotal() {
			return messageTotal;
		}

		public long getMessageTotalLoss() {
			return messageTotalLoss;
		}

		public Map<String, AtomicLong> getMessageTotalLosses() {
			return messageTotalLosses;
		}

		public Map<String, AtomicLong> getMessageTotals() {
			return messageTotals;
		}

		public long getNetworkTimeError() {
			return networkTimeError;
		}

		public long getPigeonTimeError() {
			return pigeonTimeError;
		}

		public int getProcessDelayCount() {
			return processDelayCount;
		}

		public double getProcessDelaySum() {
			return processDelaySum;
		}
	}

}
