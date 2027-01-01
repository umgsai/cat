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
package com.dianping.cat.report.page.state;

import java.util.Set;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.state.model.entity.Detail;
import com.dianping.cat.consumer.state.model.entity.Message;
import com.dianping.cat.consumer.state.model.entity.ProcessDomain;
import com.dianping.cat.consumer.state.model.entity.StateReport;
import com.dianping.cat.helper.TimeHelper;

public class StateHourlyGraphVisitor extends StateDisplay {

	protected Double[] data = null;

	protected int maxSize;

	protected long start;

	protected String domain = "";

	protected String attribute = "";

	public StateHourlyGraphVisitor(String ip, Set<String> fakeDomains, String key, int maxSize) {
		super(ip, fakeDomains);

		this.maxSize = maxSize;
		int index = key.indexOf(":");

		if (index > -1) {
			domain = key.substring(0, index);
			attribute = key.substring(index + 1);
		} else {
			attribute = key;
		}
	}

	public Double[] getData() {
		return data;
	}

	@Override
	public void visitDetail(Detail detail) {
		super.visitDetail(detail);

		long id = detail.getId();
		Detail d = processDomain.findOrCreateDetail(detail.getId());
		int minute = (int) ((id - start) / TimeHelper.ONE_MINUTE);

		if (attribute.equalsIgnoreCase("total")) {
			data[minute] = (double) d.getTotal();
		} else if (attribute.equalsIgnoreCase("totalLoss")) {
			data[minute] = (double) d.getTotalLoss();
		} else if (attribute.equalsIgnoreCase("size")) {
			data[minute] = (double) d.getSize() / 1024 / 1024;
		}
	}

	@Override
	public void visitMessage(Message message) {
		if (StringUtils.isEmpty(domain)) {
			super.visitMessage(message);

			long id = message.getId();
			Message msg = getMachine().findOrCreateMessage(id);
			int minute = (int) (id - start) / 60000;

			if (attribute.equalsIgnoreCase("total")) {
				data[minute] = (double) msg.getTotal();
			} else if (attribute.equalsIgnoreCase("totalLoss")) {
				data[minute] = (double) msg.getTotalLoss();
			} else if (attribute.equalsIgnoreCase("avgTps")) {
				data[minute] = (double) msg.getTotal();
			} else if (attribute.equalsIgnoreCase("maxTps")) {
				data[minute] = (double) msg.getTotal();
			} else if (attribute.equalsIgnoreCase("dump")) {
				data[minute] = (double) msg.getDump();
			} else if (attribute.equalsIgnoreCase("dumpLoss")) {
				data[minute] = (double) msg.getDumpLoss();
			} else if (attribute.equalsIgnoreCase("pigeonTimeError")) {
				data[minute] = (double) msg.getPigeonTimeError();
			} else if (attribute.equalsIgnoreCase("networkTimeError")) {
				data[minute] = (double) msg.getNetworkTimeError();
			} else if (attribute.equalsIgnoreCase("blockTotal")) {
				data[minute] = (double) msg.getBlockTotal();
			} else if (attribute.equalsIgnoreCase("blockLoss")) {
				data[minute] = (double) msg.getBlockLoss();
			} else if (attribute.equalsIgnoreCase("blockTime")) {
				data[minute] = (double) msg.getBlockTime() * 1.0 / 60 / 1000;
			} else if (attribute.equalsIgnoreCase("size")) {
				data[minute] = (double) msg.getSize() / 1024 / 1024;
			} else if (attribute.equalsIgnoreCase("delayAvg")) {
				if (msg.getDelayCount() > 0) {
					data[minute] = msg.getDelaySum() / msg.getDelayCount();
				}
			}
		}
	}

	@Override
	public void visitProcessDomain(ProcessDomain processDomain) {
		if (StringUtils.isNotEmpty(domain) && domain.equals(processDomain.getName())) {
			super.visitProcessDomain(processDomain);
		}
	}

	@Override
	public void visitStateReport(StateReport stateReport) {
		data = new Double[maxSize];
		start = stateReport.getStartTime().getTime();
		long current = System.currentTimeMillis();
		current -= current % Constants.HOUR;
		long size = maxSize;

		if (start == current) {
			long minute = (System.currentTimeMillis()) / 1000 / 60 % 60;
			size = (int) minute + 1;
		}
		for (int i = 0; i < size; i++) {
			data[i] = 0.0;
		}
		super.visitStateReport(stateReport);
	}

}
