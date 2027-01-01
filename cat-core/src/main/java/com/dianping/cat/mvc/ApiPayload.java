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
package com.dianping.cat.mvc;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(prefix = "m_")
public class ApiPayload {

	@Setter
	private String m_ipAddress;

	@Setter
	private String m_messageId;

	@Setter
	private boolean m_waterfall;

	@Setter
	private String m_name;

	@Setter
	private String m_city;

	@Setter
	private String m_channel;

	@Setter
	private String m_threadId;

	@Setter
	private String m_type;

	@Setter
	private String m_metricType;

	@Setter
	private String m_database;

	@Setter
	private String m_province;

	@Setter
	private String m_queryType;

	@Setter
	private int m_min = -1;

	@Setter
	private int m_max = -1;

	@Setter
	private String m_cdn = "ALL";

	public String getCdn() {
		return m_cdn;
	}

	public String getChannel() {
		return m_channel;
	}

	public String getCity() {
		return m_city;
	}

	public String getDatabase() {
		return m_database;
	}

	public String getIpAddress() {
		return m_ipAddress;
	}

	public int getMax() {
		return m_max;
	}

	public String getMessageId() {
		return m_messageId;
	}

	public String getMetricType() {
		return m_metricType;
	}

	public int getMin() {
		return m_min;
	}

	public String getName() {
		return m_name;
	}

	public String getProvince() {
		return m_province;
	}

	public String getQueryType() {
		return m_queryType;
	}

	public String getThreadId() {
		return m_threadId;
	}

	public String getType() {
		return m_type;
	}

	public boolean isWaterfall() {
		return m_waterfall;
	}

	public void setMeticType(String metricType) {
		setMetricType(metricType);
	}

}
