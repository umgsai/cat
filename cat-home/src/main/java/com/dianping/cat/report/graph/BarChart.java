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
package com.dianping.cat.report.graph;

import java.util.List;

import com.dianping.cat.helper.JsonBuilder;

import lombok.Setter;
import lombok.experimental.Accessors;

public class BarChart {

	@Setter
	@Accessors(chain = true)
	private String title;

	@Setter
	@Accessors(chain = true)
	private String serieName;

	private String yAxis;

	private List<String> xAxis;

	@Setter
	private List<Double> values;

	public String getTitle() {
		return title;
	}

	public String getSerieName() {
		return serieName;
	}

	public String getyAxis() {
		return yAxis;
	}

	public BarChart setyAxis(String yAxis) {
		this.yAxis = yAxis;
		return this;
	}

	public List<String> getxAxis() {
		return xAxis;
	}

	public void setxAxis(List<String> xAxis) {
		this.xAxis = xAxis;
	}

	public String getxAxisJson() {
		return new JsonBuilder().toJson(xAxis);
	}

	public String getValuesJson() {
		return new JsonBuilder().toJson(values);
	}

	public List<Double> getValues() {
		return values;
	}

}
