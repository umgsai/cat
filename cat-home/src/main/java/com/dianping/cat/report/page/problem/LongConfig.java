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
package com.dianping.cat.report.page.problem;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class LongConfig {
	@Setter
	private int sqlThreshold = 50;

	@Setter
	private int urlThreshold = 1000;

	@Setter
	private int serviceThreshold = 50;

	@Setter
	private int cacheThreshold = 10;

	@Setter
	private int callThreshold = 50;

	public int getCacheThreshold() {
		return cacheThreshold;
	}

	public int getCallThreshold() {
		return callThreshold;
	}

	public int getServiceThreshold() {
		return serviceThreshold;
	}

	public int getSqlThreshold() {
		return sqlThreshold;
	}

	public int getUrlThreshold() {
		return urlThreshold;
	}

}
