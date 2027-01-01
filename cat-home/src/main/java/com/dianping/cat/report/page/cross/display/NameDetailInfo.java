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
package com.dianping.cat.report.page.cross.display;

import com.dianping.cat.consumer.cross.model.entity.Name;

import lombok.Setter;

public class NameDetailInfo {

	@Setter
	private String type;

	@Setter
	private double avg;

	@Setter
	private long failureCount;

	@Setter
	private double failurePercent;

	@Setter
	private String id;

	@Setter
	private String ip;

	private long seconds;

	@Setter
	private double sum;

	@Setter
	private long totalCount;

	private double tps;

	public NameDetailInfo(long seconds, String id, String ip, String type) {
		this.seconds = seconds;
		this.id = id;
		this.ip = ip;
		this.type = type;
	}

	public double getAvg() {
		return avg;
	}

	public long getFailureCount() {
		return failureCount;
	}

	public double getFailurePercent() {
		return failurePercent;
	}

	public String getId() {
		return id;
	}

	public String getIp() {
		return ip;
	}

	public double getSum() {
		return sum;
	}

	public long getTotalCount() {
		return totalCount;
	}

	public double getTps() {
		return tps;
	}

	public String getType() {
		return type;
	}

	public void mergeName(Name name) {
		totalCount += name.getTotalCount();
		failureCount += name.getFailCount();
		sum += name.getSum();

		if (totalCount > 0) {
			avg = sum / (double) totalCount;
			failurePercent = (double) failureCount / (double) totalCount;
		}
		if (seconds > 0) {
			tps = totalCount / (double) seconds;
		}
	}
}
