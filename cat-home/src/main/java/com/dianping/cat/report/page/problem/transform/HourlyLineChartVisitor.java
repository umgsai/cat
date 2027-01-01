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
package com.dianping.cat.report.page.problem.transform;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.entity.Segment;
import com.dianping.cat.consumer.problem.model.transform.BaseVisitor;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.report.graph.LineChart;

public class HourlyLineChartVisitor extends BaseVisitor {

	private static final int SIZE = 60;

	private String ip;

	private String type;

	private String state;

	private LineChart graphItem = new LineChart();

	private Date start;

	private Map<Integer, Integer> value = new LinkedHashMap<Integer, Integer>();

	public HourlyLineChartVisitor(String ip, String type, String state, Date start) {
		this.ip = ip;
		this.type = type;
		this.state = state;
		this.start = start;

		graphItem.setSize(SIZE);
		graphItem.setStep(TimeHelper.ONE_MINUTE);
		graphItem.setStart(start);
	}

	private String buildSubTitle() {
		String subTitle = type;
		if (StringUtils.isNotEmpty(state)) {
			subTitle += ":" + state;
		}
		return subTitle;
	}

	public LineChart getGraphItem() {
		Double[] value = new Double[SIZE];
		long minute = (System.currentTimeMillis()) / 1000 / 60 % 60;
		long current = System.currentTimeMillis();
		current -= current % Constants.HOUR;
		long size = (int) minute + 1;

		if (start.getTime() < current) {
			size = SIZE;
		}

		for (int i = 0; i < size; i++) {
			value[i] = 0.0;
		}

		for (int i = 0; i < SIZE; i++) {
			Integer temp = this.value.get(i);

			if (temp != null) {
				value[i] = temp.doubleValue();
			}
		}
		graphItem.add(buildSubTitle(), value);
		return graphItem;
	}

	@Override
	public void visitEntity(Entity entity) {
		String type = entity.getType();
		String state = entity.getStatus();

		if (this.state == null) {
			if (type.equals(this.type)) {
				super.visitEntity(entity);
			}
		} else {
			if (type.equals(this.type) && state.equals(this.state)) {
				super.visitEntity(entity);
			}
		}
	}

	@Override
	public void visitMachine(Machine machine) {
		if (Constants.ALL.equals(ip) || ip.equals(machine.getIp())) {
			super.visitMachine(machine);
		}
	}

	@Override
	public void visitSegment(Segment segment) {
		int minute = segment.getId();
		int count = segment.getCount();

		Integer temp = value.get(minute);
		if (temp == null) {
			value.put(minute, count);
		} else {
			value.put(minute, count + temp);
		}
	}

}
