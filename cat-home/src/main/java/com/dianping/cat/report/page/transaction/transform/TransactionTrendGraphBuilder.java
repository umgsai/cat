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
package com.dianping.cat.report.page.transaction.transform;

import java.util.HashMap;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.Cat;
import com.dianping.cat.consumer.GraphTrendUtil;
import com.dianping.cat.consumer.transaction.model.entity.GraphTrend;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TransactionTrendGraphBuilder {

	public static final String COUNT = "count";

	public static final String FAIL = "fail";

	public static final String AVG = "avg";

	public class TransactionReportVisitor extends BaseVisitor {

		private String ip;

		private String type;

		private String name;

		private Map<String, double[]> datas = new HashMap<String, double[]>();

		public TransactionReportVisitor(String ip, String type, String name) {
			this.ip = ip;
			this.type = type;
			this.name = name;
		}

		public Map<String, double[]> getDatas() {
			return datas;
		}

		private double[] parseToDouble(String str) {
			if (StringUtils.isNotEmpty(str)) {
				String[] strs = str.split(GraphTrendUtil.GRAPH_SPLITTER);
				double[] result = new double[strs.length];

				for (int i = 0; i < strs.length; i++) {
					try {
						result[i] = Double.parseDouble(strs[i]);
					} catch (Exception e) {
						log.warn("TransactionReportVisitor.parseToDouble failed.", e);
						result[i] = 0.0;
						Cat.logError(e);
					}
				}
				return result;
			} else {
				return null;
			}
		}

		private void resolveGraphTrend(GraphTrend graph) {
			if (graph != null) {
				datas.put(AVG, parseToDouble(graph.getAvg()));
				datas.put(COUNT, parseToDouble(graph.getCount()));
				datas.put(FAIL, parseToDouble(graph.getFails()));
			}
		}

		@Override
		public void visitMachine(Machine machine) {
			if (machine.getIp().equalsIgnoreCase(ip)) {
				super.visitMachine(machine);
			}
		}

		@Override
		public void visitName(TransactionName name) {
			String id = name.getId();

			if (id != null && id.equalsIgnoreCase(this.name)) {
				resolveGraphTrend(name.getGraphTrend());
			}
		}

		@Override
		public void visitType(TransactionType type) {
			String id = type.getId();

			if (id.equalsIgnoreCase(this.type)) {
				if (StringUtils.isEmpty(name)) {
					resolveGraphTrend(type.getGraphTrend());
				} else {
					super.visitType(type);
				}
			}
		}
	}

}
