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
package com.dianping.cat.report.page.matrix;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.dianping.cat.Cat;
import com.dianping.cat.consumer.matrix.model.entity.Matrix;
import com.dianping.cat.consumer.matrix.model.entity.MatrixReport;
import com.dianping.cat.consumer.matrix.model.entity.Ratio;

public class DisplayMatrix {
	private Map<String, MatrixItem> matrix = new TreeMap<String, MatrixItem>();

	private String sortBy = "name";

	public DisplayMatrix(MatrixReport report) {
		if (report == null) {
			return;
		}
		Map<String, Matrix> reportMatrixs = report.getMatrixs();
		for (Matrix matrix : reportMatrixs.values()) {
			String key = matrix.getName();
			MatrixItem item = this.matrix.get(key);
			if (item == null) {
				item = new MatrixItem();
				item.setBaseInfo(matrix);
				item.setCacheInfo(matrix);
				item.setCallInfo(matrix);
				item.setSQLInfo(matrix);
				this.matrix.put(key, item);
			} else {
				Cat.logError(new RuntimeException("Inter errer in matrix analyers!"));
			}
		}
	}

	public List<MatrixItem> getMatrixs() {
		List<MatrixItem> result = new ArrayList<MatrixItem>(matrix.values());
		Collections.sort(result, new MatrixItemCompartor(sortBy));
		return result;
	}

	public DisplayMatrix setSortBy(String sort) {
		if (sort != null) {
			sortBy = sort;
		}
		return this;
	}

	public static class MatrixItem {
		private double avg;

		private double cacheAvg;

		private int cacheMax;

		private int cacheMin;

		private int cacheTime;

		private double cacheTimePercent;

		private double callAvg;

		private int callMax;

		private int callMin;

		private int callTime;

		private String callUrl;

		private String sqlUrl;

		private String cacheUrl;

		private double callTimePercent;

		private int count;

		private String name;

		private double sqlAvg;

		private int sqlMax;

		private int sqlMin;

		private int sqlTime;

		private double sqlTimePercent;

		private String type;

		private String url;

		public double getAvg() {
			return avg;
		}

		public double getCacheAvg() {
			return cacheAvg;
		}

		public int getCacheMax() {
			return cacheMax;
		}

		public int getCacheMin() {
			return cacheMin;
		}

		public int getCacheTime() {
			return cacheTime;
		}

		public double getCacheTimePercent() {
			return cacheTimePercent;
		}

		public String getCacheUrl() {
			return cacheUrl;
		}

		public double getCallAvg() {
			return callAvg;
		}

		public int getCallMax() {
			return callMax;
		}

		public int getCallMin() {
			return callMin;
		}

		public int getCallTime() {
			return callTime;
		}

		public double getCallTimePercent() {
			return callTimePercent;
		}

		public String getCallUrl() {
			return callUrl;
		}

		public int getCount() {
			return count;
		}

		public String getName() {
			return String.valueOf(name);
		}

		public double getSqlAvg() {
			return sqlAvg;
		}

		public int getSqlMax() {
			return sqlMax;
		}

		public int getSqlMin() {
			return sqlMin;
		}

		public int getSqlTime() {
			return sqlTime;
		}

		public double getSqlTimePercent() {
			return sqlTimePercent;
		}

		public String getSqlUrl() {
			return sqlUrl;
		}

		public String getType() {
			return String.valueOf(type);
		}

		public String getUrl() {
			return url;
		}

		public void setBaseInfo(Matrix matrix) {
			type = matrix.getType();
			name = matrix.getName();
			count = matrix.getCount();
			if (matrix.getCount() > 0) {
				avg = (double) matrix.getTotalTime() / (double) matrix.getCount() / (double) 1000;
			}
			url = matrix.getUrl();
		}

		public void setCacheInfo(Matrix matrix) {
			Ratio ratio = matrix.getRatios().get("Cache");
			if (ratio == null) {
				return;
			}

			cacheMin = ratio.getMin();
			cacheMax = ratio.getMax();
			cacheUrl = ratio.getUrl();
			if (matrix.getCount() > 0) {
				cacheAvg = (double) ratio.getTotalCount() / (double) matrix.getCount();
			}
			if (cacheAvg > 0) {
				cacheTime = (int) ((double) ratio.getTotalTime() / 1000 / cacheAvg / count);
			}
			if (matrix.getTotalTime() > 0) {
				cacheTimePercent = (double) ratio.getTotalTime() / (double) (matrix.getTotalTime());
			}
		}

		public void setCallInfo(Matrix matrix) {
			Ratio ratio = matrix.getRatios().get("Call");
			if (ratio == null) {
				return;
			}

			callMin = ratio.getMin();
			callMax = ratio.getMax();
			callUrl = ratio.getUrl();
			if (matrix.getCount() > 0) {
				callAvg = (double) ratio.getTotalCount() / (double) matrix.getCount();
			}
			if (callAvg > 0) {
				callTime = (int) ((double) ratio.getTotalTime() / 1000 / callAvg / count);
			}
			if (matrix.getTotalTime() > 0) {
				callTimePercent = (double) ratio.getTotalTime() / (double) (matrix.getTotalTime());
			}
		}

		public void setSQLInfo(Matrix matrix) {
			Ratio ratio = matrix.getRatios().get("SQL");
			if (ratio == null) {
				return;
			}

			sqlMin = ratio.getMin();
			sqlMax = ratio.getMax();
			sqlUrl = ratio.getUrl();
			if (matrix.getCount() > 0) {
				sqlAvg = (double) ratio.getTotalCount() / (double) matrix.getCount();
			}
			if (sqlAvg > 0) {
				sqlTime = (int) ((double) ratio.getTotalTime() / 1000 / sqlAvg / count);
			}
			if (matrix.getTotalTime() > 0) {
				sqlTimePercent = (double) ratio.getTotalTime() / (double) (matrix.getTotalTime());
			}
		}
	}

	public static class MatrixItemCompartor implements Comparator<MatrixItem> {
		private String sort;

		public MatrixItemCompartor(String sort) {
			this.sort = sort;
		}

		@Override
		public int compare(MatrixItem o1, MatrixItem o2) {
			if (sort.equalsIgnoreCase("name")) {
				if (o2.getType().equals(o1.getType())) {
					return o1.getName().compareTo(o2.getName());
				} else {
					return o1.getType().compareTo(o2.getType());
				}
			}
			if (sort.equalsIgnoreCase("count")) {
				return o2.getCount() - o1.getCount();
			}
			if (sort.equalsIgnoreCase("time")) {
				return (int) (o2.getAvg() * 100 - o1.getAvg() * 100);
			}
			if (sort.equalsIgnoreCase("CallMinCount")) {
				return o2.getCallMin() - o1.getCallMin();
			}
			if (sort.equalsIgnoreCase("CallMaxCount")) {
				return o2.getCallMax() - o1.getCallMax();
			}
			if (sort.equalsIgnoreCase("CallAvgCount")) {
				return (int) (o2.getCallAvg() * 100 - o1.getCallAvg() * 100);
			}
			if (sort.equalsIgnoreCase("CallAvgTotalTime")) {
				return o2.getCallTime() - o1.getCallTime();
			}
			if (sort.equalsIgnoreCase("callTimePercent")) {
				return (int) (o2.getCallTimePercent() * 100 - o1.getCallTimePercent() * 100);
			}
			if (sort.equalsIgnoreCase("SqlMinCount")) {
				return o2.getSqlMin() - o1.getSqlMin();
			}
			if (sort.equalsIgnoreCase("SqlMaxCount")) {
				return o2.getSqlMax() - o1.getSqlMax();
			}
			if (sort.equalsIgnoreCase("SqlAvgCount")) {
				return (int) (o2.getSqlAvg() * 100 - o1.getSqlAvg() * 100);
			}
			if (sort.equalsIgnoreCase("SqlAvgTotalTime")) {
				return o2.getSqlTime() - o1.getSqlTime();
			}
			if (sort.equalsIgnoreCase("SqlTimePercent")) {
				return (int) (o2.getSqlTimePercent() * 100 - o1.getSqlTimePercent() * 100);
			}
			if (sort.equalsIgnoreCase("CacheMinCount")) {
				return o2.getCacheMin() - o1.getCacheMin();
			}
			if (sort.equalsIgnoreCase("CacheMaxCount")) {
				return o2.getCacheMax() - o1.getCacheMax();
			}
			if (sort.equalsIgnoreCase("CacheAvgCount")) {
				return (int) (o2.getCacheAvg() * 100 - o1.getCacheAvg() * 100);
			}
			if (sort.equalsIgnoreCase("CacheAvgTotalTime")) {
				return o2.getCacheTime() - o1.getCacheTime();
			}
			if (sort.equalsIgnoreCase("CacheTimePercent")) {
				return (int) (o2.getCacheTimePercent() * 100 - o1.getCacheTimePercent() * 100);
			}
			return 0;
		}
	}
}
