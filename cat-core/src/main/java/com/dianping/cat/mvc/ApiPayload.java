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

public class ApiPayload {

	private String m_ipAddress;

	private String m_messageId;

	private boolean m_waterfall;

	private String m_name;

	private String m_city;

	private String m_channel;

	private String m_threadId;

	private String m_type;

	private String m_metricType;

	private String m_database;

	private String m_province;

	private String m_queryType;

	private int m_min = -1;

	private int m_max = -1;

	private String m_cdn = "ALL";

	public String getCdn() {
		return m_cdn;
	}

	public void setCdn(String cdn) {
		m_cdn = cdn;
	}

	public String getChannel() {
		return m_channel;
	}

	public void setChannel(String channel) {
		m_channel = channel;
	}

	public String getCity() {
		return m_city;
	}

	public void setCity(String city) {
		m_city = city;
	}

	public String getDatabase() {
		return m_database;
	}

	public void setDatabase(String database) {
		m_database = database;
	}

	public String getIpAddress() {
		return m_ipAddress;
	}

	public void setIpAddress(String ipAddress) {
		m_ipAddress = ipAddress;
	}

	public int getMax() {
		return m_max;
	}

	public void setMax(int max) {
		m_max = max;
	}

	public String getMessageId() {
		return m_messageId;
	}

	public void setMessageId(String messageId) {
		m_messageId = messageId;
	}

	public String getMetricType() {
		return m_metricType;
	}

	public void setMetricType(String metricType) {
		m_metricType = metricType;
	}

	public int getMin() {
		return m_min;
	}

	public void setMin(int min) {
		m_min = min;
	}

	public String getName() {
		return m_name;
	}

	public void setName(String name) {
		m_name = name;
	}

	public String getProvince() {
		return m_province;
	}

	public void setProvince(String province) {
		m_province = province;
	}

	public String getQueryType() {
		return m_queryType;
	}

	public void setQueryType(String queryType) {
		m_queryType = queryType;
	}

	public String getThreadId() {
		return m_threadId;
	}

	public void setThreadId(String threadId) {
		m_threadId = threadId;
	}

	public String getType() {
		return m_type;
	}

	public void setType(String type) {
		m_type = type;
	}

	public boolean isWaterfall() {
		return m_waterfall;
	}

	public void setWaterfall(boolean waterfall) {
		m_waterfall = waterfall;
	}

	public void setMeticType(String metricType) {
		setMetricType(metricType);
	}

}
