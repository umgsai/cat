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

public class ApiPayload {

	@Setter
	private String ipAddress;

	@Setter
	private String messageId;

	@Setter
	private boolean waterfall;

	@Setter
	private String name;

	@Setter
	private String city;

	@Setter
	private String channel;

	@Setter
	private String threadId;

	@Setter
	private String type;

	@Setter
	private String metricType;

	@Setter
	private String database;

	@Setter
	private String province;

	@Setter
	private String queryType;

	@Setter
	private int min = -1;

	@Setter
	private int max = -1;

	@Setter
	private String cdn = "ALL";

	public String getCdn() {
		return cdn;
	}

	public String getChannel() {
		return channel;
	}

	public String getCity() {
		return city;
	}

	public String getDatabase() {
		return database;
	}

	public String getIpAddress() {
		return ipAddress;
	}

	public int getMax() {
		return max;
	}

	public String getMessageId() {
		return messageId;
	}

	public String getMetricType() {
		return metricType;
	}

	public int getMin() {
		return min;
	}

	public String getName() {
		return name;
	}

	public String getProvince() {
		return province;
	}

	public String getQueryType() {
		return queryType;
	}

	public String getThreadId() {
		return threadId;
	}

	public String getType() {
		return type;
	}

	public boolean isWaterfall() {
		return waterfall;
	}

	public void setMeticType(String metricType) {
		setMetricType(metricType);
	}

}
