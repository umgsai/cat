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

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.state.model.entity.Detail;
import com.dianping.cat.consumer.state.model.entity.Machine;
import com.dianping.cat.consumer.state.model.entity.Message;
import com.dianping.cat.consumer.state.model.entity.StateReport;
import com.dianping.cat.consumer.state.model.transform.BaseVisitor;
import com.dianping.cat.helper.TimeHelper;

public class StateHistoryGraphVisitor extends BaseVisitor {

	private double[] data = null;

	private String ip;

	private long start;

	private long currentStart;

	private String attribute = "";

	private long gap;

	private StateReport stateReport;

	public StateHistoryGraphVisitor(String ip, long start, long end, String key) {
		this.ip = ip;
		this.start = start;
		attribute = key;

		if (end - start > TimeHelper.ONE_DAY) {
			gap = TimeHelper.ONE_DAY;
		} else {
			gap = TimeHelper.ONE_HOUR;
		}
		int size = (int) ((end - start) / gap);
		data = new double[size];
	}

	public double[] getData() {
		return data;
	}

	protected Machine mergerMachine(Machine old, Machine other) {
		old.setAvgTps(old.getAvgTps() + other.getAvgTps());
		old.setTotal(old.getTotal() + other.getTotal());
		old.setTotalLoss(old.getTotalLoss() + other.getTotalLoss());
		old.setDump(old.getDump() + other.getDump());
		old.setDumpLoss(old.getDumpLoss() + other.getDumpLoss());
		old.setSize(old.getSize() + other.getSize());
		old.setDelaySum(old.getDelaySum() + other.getDelaySum());
		old.setDelayCount(old.getDelayCount() + other.getDelayCount());
		old.setBlockTotal(old.getBlockTotal() + other.getBlockTotal());
		old.setBlockLoss(old.getBlockLoss() + other.getBlockLoss());
		old.setBlockTime(old.getBlockTime() + other.getBlockTime());
		old.setPigeonTimeError(old.getPigeonTimeError() + other.getPigeonTimeError());
		old.setNetworkTimeError(old.getNetworkTimeError() + other.getNetworkTimeError());

		if (other.getMaxTps() > old.getMaxTps()) {
			old.setMaxTps(other.getMaxTps());
		}

		long count = old.getDelayCount();
		double sum = old.getDelaySum();

		if (count > 0) {
			old.setDelayAvg(sum / count);
		}
		return old;
	}

	@Override
	public void visitDetail(Detail detail) {
	}

	@Override
	public void visitMachine(Machine machine) {
		String ip = machine.getIp();
		Machine m = stateReport.findOrCreateMachine(this.ip);

		if (this.ip.equals(Constants.ALL) || this.ip.equalsIgnoreCase(ip)) {
			if (gap == TimeHelper.ONE_HOUR) {
				for (Message message : machine.getMessages().values()) {
					visitMessage(message);
				}
			} else {
				mergerMachine(m, machine);
				int day = (int) ((currentStart - start) / TimeHelper.ONE_DAY);

				if (attribute.equalsIgnoreCase("total")) {
					data[day] = m.getTotal();
				} else if (attribute.equalsIgnoreCase("totalLoss")) {
					data[day] = m.getTotalLoss();
				} else if (attribute.equalsIgnoreCase("avgTps")) {
					data[day] = m.getAvgTps();
				} else if (attribute.equalsIgnoreCase("maxTps")) {
					data[day] = m.getMaxTps();
				} else if (attribute.equalsIgnoreCase("dump")) {
					data[day] = m.getDump();
				} else if (attribute.equalsIgnoreCase("dumpLoss")) {
					data[day] = m.getDumpLoss();
				} else if (attribute.equalsIgnoreCase("pigeonTimeError")) {
					data[day] = m.getPigeonTimeError();
				} else if (attribute.equalsIgnoreCase("networkTimeError")) {
					data[day] = m.getNetworkTimeError();
				} else if (attribute.equalsIgnoreCase("blockTotal")) {
					data[day] = m.getBlockTotal();
				} else if (attribute.equalsIgnoreCase("blockLoss")) {
					data[day] = m.getBlockLoss();
				} else if (attribute.equalsIgnoreCase("blockTime")) {
					data[day] = m.getBlockTime() * 1.0 / 60 / 1000;
				} else if (attribute.equalsIgnoreCase("size")) {
					data[day] = m.getSize() / 1024 / 1024;
				} else if (attribute.equalsIgnoreCase("delayAvg")) {
					if (m.getDelayCount() > 0) {
						data[day] = m.getDelaySum() / m.getDelayCount();
					}
				}
			}
		}
	}

	@Override
	public void visitMessage(Message message) {
		int hour = (int) ((currentStart - start) / TimeHelper.ONE_HOUR);

		if (attribute.equalsIgnoreCase("total")) {
			data[hour] += (double) message.getTotal();
		} else if (attribute.equalsIgnoreCase("totalLoss")) {
			data[hour] += (double) message.getTotalLoss();
		} else if (attribute.equalsIgnoreCase("avgTps")) {
			data[hour] += (double) message.getTotal();
		} else if (attribute.equalsIgnoreCase("maxTps")) {
			data[hour] += (double) message.getTotal();
		} else if (attribute.equalsIgnoreCase("dump")) {
			data[hour] += (double) message.getDump();
		} else if (attribute.equalsIgnoreCase("dumpLoss")) {
			data[hour] += (double) message.getDumpLoss();
		} else if (attribute.equalsIgnoreCase("pigeonTimeError")) {
			data[hour] += (double) message.getPigeonTimeError();
		} else if (attribute.equalsIgnoreCase("networkTimeError")) {
			data[hour] += (double) message.getNetworkTimeError();
		} else if (attribute.equalsIgnoreCase("blockTotal")) {
			data[hour] += (double) message.getBlockTotal();
		} else if (attribute.equalsIgnoreCase("blockLoss")) {
			data[hour] += (double) message.getBlockLoss();
		} else if (attribute.equalsIgnoreCase("blockTime")) {
			data[hour] += (double) message.getBlockTime() * 1.0 / 60 / 1000;
		} else if (attribute.equalsIgnoreCase("size")) {
			data[hour] += (double) message.getSize() / 1024 / 1024;
		} else if (attribute.equalsIgnoreCase("delayAvg")) {
			if (message.getDelayCount() > 0) {
				data[hour] += message.getDelaySum() / message.getDelayCount();
			}
		}
	}

	@Override
	public void visitStateReport(StateReport stateReport) {
		currentStart = stateReport.getStartTime().getTime();
		this.stateReport = new StateReport().setDomain(stateReport.getDomain()).setStartTime(stateReport.getStartTime())
								.setEndTime(stateReport.getEndTime());

		super.visitStateReport(stateReport);
	}

}
