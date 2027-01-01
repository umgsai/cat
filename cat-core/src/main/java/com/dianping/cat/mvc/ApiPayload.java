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

import lombok.Getter;
import lombok.Setter;

public class ApiPayload {

	@Getter
	@Setter
	private String ipAddress;

	@Getter
	@Setter
	private String messageId;

	@Getter
	@Setter
	private boolean waterfall;

	@Getter
	@Setter
	private String name;

	@Getter
	@Setter
	private String city;

	@Getter
	@Setter
	private String channel;

	@Getter
	@Setter
	private String threadId;

	@Getter
	@Setter
	private String type;

	@Getter
	@Setter
	private String metricType;

	@Getter
	@Setter
	private String database;

	@Getter
	@Setter
	private String province;

	@Getter
	@Setter
	private String queryType;

	@Getter
	@Setter
	private int min = -1;

	@Getter
	@Setter
	private int max = -1;

	@Getter
	@Setter
	private String cdn = "ALL";

	public void setMeticType(String metricType) {
		setMetricType(metricType);
	}

}
