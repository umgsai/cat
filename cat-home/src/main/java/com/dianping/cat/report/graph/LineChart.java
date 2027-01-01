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

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.dianping.cat.helper.JsonBuilder;

import lombok.Setter;
import lombok.experimental.Accessors;

public class LineChart {

	private transient SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm");

	@Setter
	@Accessors(chain = true)
	private int size;

	@Setter
	@Accessors(chain = true)
	private long step;

	private String start;

	@Setter
	@Accessors(chain = true)
	private List<String> subTitles = new ArrayList<String>();

	@Setter
	@Accessors(chain = true)
	private String title;

	@Setter
	@Accessors(chain = true)
	private String unit = "Value/分钟";

	@Setter
	@Accessors(chain = true)
	private String id;

	@Setter
	@Accessors(chain = true)
	private String htmlTitle;

	@Setter
	@Accessors(chain = true)
	private List<double[]> values = new ArrayList<double[]>();

	private List<Double[]> valueObjects = new ArrayList<Double[]>();

	@Setter
	@Accessors(chain = true)
	private List<Map<Long, Double>> datas = new ArrayList<Map<Long, Double>>();

	private double[] ylabel;

	private Double minYlabel = 0D;

	@Setter
	@Accessors(chain = true)
	private Double maxYlabel;

	@Setter
	private long minTickInterval;

	private boolean yEnabled = true;

	public LineChart() {
	}

	public LineChart add(String title, Double[] value) {
		subTitles.add(title);
		valueObjects.add(value);
		return this;
	}

	public LineChart add(String title, Map<Long, Double> data) {
		datas.add(data);
		subTitles.add(title);
		return this;
	}

	public LineChart addSubTitle(String title) {
		subTitles.add(title);
		return this;
	}

	public LineChart addValue(double[] value) {
		values.add(value);
		return this;
	}

	public List<Map<Long, Double>> getDatas() {
		return datas;
	}

	public String getHtmlTitle() {
		if (htmlTitle == null) {
			return title;
		} else {
			return htmlTitle;
		}
	}

	public String getId() {
		return id;
	}

	public String getJsonString() {
		String json = new JsonBuilder().toJson(this);
		return json;
	}

	public Double getMaxYlabel() {
		return maxYlabel;
	}

	public Double getMinYlable() {
		return minYlabel;
	}

	public LineChart setMinYlable(Double minYlable) {
		minYlabel = minYlable;
		return this;
	}

	public int getSize() {
		return size;
	}

	public String getStart() {
		return start;
	}

	public LineChart setStart(Date start) {
		this.start = dateFormat.format(start);
		return this;
	}

	public long getStep() {
		return step;
	}

	public List<String> getSubTitles() {
		return subTitles;
	}

	public String getTitle() {
		return title;
	}

	public String getUnit() {
		return unit;
	}

	public List<Double[]> getValueObjects() {
		return valueObjects;
	}

	public List<double[]> getValues() {
		return values;
	}

	public double[] getValues(int index) {
		int size = values.size();

		if (index > size) {
			return null;
		} else {
			return values.get(index);
		}
	}

	public double[] getYlable() {
		return ylabel;
	}

	public LineChart setYlable(double[] ylable) {
		if (ylable == null) {
			ylabel = new double[0];
		} else {
			ylabel = Arrays.copyOf(ylable, ylable.length);
		}
		return this;
	}

	public boolean isyEnabled() {
		return yEnabled;
	}

	public void setyEnabled(boolean yEnabled) {
		this.yEnabled = yEnabled;
	}

	public long getMinTickInterval() {
		return minTickInterval;
	}

	public double queryMinYlable(final Map<String, Double[]> datas) {
		double min = Double.MAX_VALUE;

		for (Double[] data : datas.values()) {
			if (data.length > 0) {
				List<Double> dataList = Arrays.asList(data);
				double tmp = Collections.min(dataList);

				if (min > tmp) {
					min = tmp;
				}
			}
		}
		return min;
	}

	public double queryMinYlable(final double[] datas) {
		double min = Double.MAX_VALUE;

		for (int i = 0; i < datas.length; i++) {
			if (datas[i] < min) {
				min = datas[i];
			}
		}
		return min;
	}

	public String toString() {
		return new JsonBuilder().toJson(this);
	}
}
