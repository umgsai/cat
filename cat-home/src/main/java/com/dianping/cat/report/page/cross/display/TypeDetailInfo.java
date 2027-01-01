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

@Accessors(chain = true, prefix = "m_")
public class TypeDetailInfo {

	@Setter
	private double m_avg;

	@Setter
	private long m_failureCount;

	@Setter
	private double m_failurePercent;

	@Setter
	private String m_projectName;

	private long m_seconds;

	@Setter
	private double m_sum;

	@Setter
	private long m_totalCount;

	private double m_tps;

	@Setter
	private String m_type;

	@Setter
	private String m_ip;

	public TypeDetailInfo(long seconds) {
		m_seconds = seconds;
	}

	public TypeDetailInfo(long seconds, String projectName) {
		m_seconds = seconds;
		m_projectName = projectName;
	}

	public double getAvg() {
		return m_avg;
	}

	public long getFailureCount() {
		return m_failureCount;
	}

	public double getFailurePercent() {
		return m_failurePercent;
	}

	public String getIp() {
		return m_ip;
	}

	public String getProjectName() {
		return m_projectName;
	}

	public double getSum() {
		return m_sum;
	}

	public long getTotalCount() {
		return m_totalCount;
	}

	public double getTps() {
		return m_tps;
	}

	public String getType() {
		return m_type;
	}

	public TypeDetailInfo mergeType(Type type) {
		m_type = type.getId();
		m_totalCount += type.getTotalCount();
		m_failureCount += type.getFailCount();
		m_sum += type.getSum();

		if (m_totalCount > 0) {
			m_avg = m_sum / (double) m_totalCount;
			m_failurePercent = (double) m_failureCount / (double) m_totalCount;
		}
		if (m_seconds > 0) {
			m_tps = m_totalCount / (double) m_seconds;
		}
		return this;
	}

	public TypeDetailInfo mergeTypeDetailInfo(TypeDetailInfo type) {
		m_totalCount += type.getTotalCount();
		m_failureCount += type.getFailureCount();
		m_sum += type.getSum();

		if (m_totalCount > 0) {
			m_avg = m_sum / (double) m_totalCount;
			m_failurePercent = (double) m_failureCount / (double) m_totalCount;
		}
		if (m_seconds > 0) {
			m_tps = m_totalCount / (double) m_seconds;
		}
		return this;
	}

}
