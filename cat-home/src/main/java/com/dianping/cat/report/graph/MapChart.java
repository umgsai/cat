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

import java.util.ArrayList;
import java.util.List;

import lombok.Setter;

public class MapChart {

	@Setter
	private String title;

	@Setter
	private String subTitle;

	@Setter
	private int min;

	@Setter
	private int max;

	@Setter
	private List<Item> dataSeries = new ArrayList<Item>();

	@Setter
	private String data;

	public String getData() {
		return data;
	}

	public String getTitle() {
		return title;
	}

	public String getSubTitle() {
		return subTitle;
	}

	public int getMin() {
		return min;
	}

	public int getMax() {
		return max;
	}

	public List<Item> getDataSeries() {
		return dataSeries;
	}

	public static class Item {

		@Setter
		private String name;

		private double value;

		public Item(String name, double value) {
			this.name = name;
			this.value = value;
		}

		public String getName() {
			return name;
		}

		public double getValue() {
			return value;
		}

		public void setValue(Double value) {
			this.value = value;
		}
	}
}