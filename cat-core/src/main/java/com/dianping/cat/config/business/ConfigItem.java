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
package com.dianping.cat.config.business;

import lombok.Setter;
import lombok.experimental.Accessors;

public class ConfigItem {
	@Setter
	@Accessors(chain = true)
	private int count;

	@Setter
	@Accessors(chain = true)
	private double value;

	@Setter
	@Accessors(chain = true)
	private boolean showCount = false;

	@Setter
	@Accessors(chain = true)
	private boolean showAvg = false;

	@Setter
	@Accessors(chain = true)
	private boolean showSum = false;

	@Setter
	@Accessors(chain = true)
	private String title;

	@Setter
	private double viewOrder = 1;

	public int getCount() {
		return count;
	}

	public String getTitle() {
		return title;
	}

	public double getValue() {
		return value;
	}

	public boolean isShowAvg() {
		return showAvg;
	}

	public boolean isShowCount() {
		return showCount;
	}

	public boolean isShowSum() {
		return showSum;
	}

	public double getViewOrder() {
		return viewOrder;
	}

}
