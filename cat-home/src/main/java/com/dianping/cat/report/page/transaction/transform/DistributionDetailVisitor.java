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

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class DistributionDetailVisitor extends BaseVisitor {

	private String type;

	private String name;

	private String ip;

	private List<DistributionDetail> details = new ArrayList<DistributionDetail>();

	public DistributionDetailVisitor(String type, String name) {
		this.type = type;
		this.name = name;
	}

	public List<DistributionDetail> getDetails() {
		Collections.sort(details, new Comparator<DistributionDetail>() {

			@Override
			public int compare(DistributionDetail o1, DistributionDetail o2) {
				long gap = o2.getTotalCount() - o1.getTotalCount();

				if (gap > 0) {
					return 1;
				} else if (gap < 0) {
					return -1;
				} else {
					return 0;
				}
			}
		});
		return details;
	}

	@Override
	public void visitMachine(Machine machine) {
		if (!Constants.ALL.equals(machine.getIp())) {
			ip = machine.getIp();

			super.visitMachine(machine);
		}
	}

	@Override
	public void visitName(TransactionName name) {
		if (this.name.equals(name.getId())) {
			DistributionDetail detail = new DistributionDetail();

			detail.setTotalCount(name.getTotalCount()).setFailCount(name.getFailCount()).setFailPercent(name.getFailPercent())
									.setIp(ip).setAvg(name.getAvg()).setMin(name.getMin()).setMax(name.getMax()).setStd(name.getStd());
			details.add(detail);
		}
	}

	@Override
	public void visitType(TransactionType type) {
		if (this.type != null && this.type.equals(type.getId())) {
			if (StringUtils.isEmpty(name)) {
				DistributionDetail detail = new DistributionDetail();

				detail.setTotalCount(type.getTotalCount()).setFailCount(type.getFailCount()).setFailPercent(type.getFailPercent())
										.setIp(ip).setAvg(type.getAvg()).setMin(type.getMin()).setMax(type.getMax()).setStd(type.getStd());
				details.add(detail);
			} else {
				super.visitType(type);
			}
		}
	}

	@Accessors(chain = true)
	public class DistributionDetail {

		@Getter
		@Setter
		private String ip;

		@Getter
		@Setter
		private long totalCount;

		@Getter
		@Setter
		private long failCount;

		@Getter
		@Setter
		private double failPercent;

		@Getter
		@Setter
		private double min;

		@Getter
		@Setter
		private double max;

		@Getter
		@Setter
		private double avg;

		@Getter
		@Setter
		private double std;

	}
}
