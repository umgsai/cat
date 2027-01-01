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

import com.dianping.cat.consumer.cross.model.entity.Type;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TypeDetailInfo {

	@Setter
	private double avg;

	@Setter
	private long failureCount;

	@Setter
	private double failurePercent;

	@Setter
	private String projectName;

	private long seconds;

	@Setter
	private double sum;

	@Setter
	private long totalCount;

	private double tps;

	@Setter
	private String type;

	@Setter
	private String ip;

	public TypeDetailInfo(long seconds) {
		this.seconds = seconds;
	}

	public TypeDetailInfo(long seconds, String projectName) {
		this.seconds = seconds;
		this.projectName = projectName;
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

	public String getIp() {
		return ip;
	}

	public String getProjectName() {
		return projectName;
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

	public TypeDetailInfo mergeType(Type type) {
		this.type = type.getId();
		totalCount += type.getTotalCount();
		failureCount += type.getFailCount();
		sum += type.getSum();

		if (totalCount > 0) {
			avg = sum / (double) totalCount;
			failurePercent = (double) failureCount / (double) totalCount;
		}
		if (seconds > 0) {
			tps = totalCount / (double) seconds;
		}
		return this;
	}

	public TypeDetailInfo mergeTypeDetailInfo(TypeDetailInfo type) {
		totalCount += type.getTotalCount();
		failureCount += type.getFailureCount();
		sum += type.getSum();

		if (totalCount > 0) {
			avg = sum / (double) totalCount;
			failurePercent = (double) failureCount / (double) totalCount;
		}
		if (seconds > 0) {
			tps = totalCount / (double) seconds;
		}
		return this;
	}

}
