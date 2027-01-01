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

import lombok.Setter;
import lombok.experimental.Accessors;

public class DistributionDetailVisitor extends BaseVisitor {

	private String m_type;

	private String m_name;

	private String m_ip;

	private List<DistributionDetail> m_details = new ArrayList<DistributionDetail>();

	public DistributionDetailVisitor(String type, String name) {
		m_type = type;
		m_name = name;
	}

	public List<DistributionDetail> getDetails() {
		Collections.sort(m_details, new Comparator<DistributionDetail>() {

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
		return m_details;
	}

	@Override
	public void visitMachine(Machine machine) {
		if (!Constants.ALL.equals(machine.getIp())) {
			m_ip = machine.getIp();

			super.visitMachine(machine);
		}
	}

	@Override
	public void visitName(TransactionName name) {
		if (m_name.equals(name.getId())) {
			DistributionDetail detail = new DistributionDetail();

			detail.setTotalCount(name.getTotalCount()).setFailCount(name.getFailCount()).setFailPercent(name.getFailPercent())
									.setIp(m_ip).setAvg(name.getAvg()).setMin(name.getMin()).setMax(name.getMax()).setStd(name.getStd());
			m_details.add(detail);
		}
	}

	@Override
	public void visitType(TransactionType type) {
		if (m_type != null && m_type.equals(type.getId())) {
			if (StringUtils.isEmpty(m_name)) {
				DistributionDetail detail = new DistributionDetail();

				detail.setTotalCount(type.getTotalCount()).setFailCount(type.getFailCount()).setFailPercent(type.getFailPercent())
										.setIp(m_ip).setAvg(type.getAvg()).setMin(type.getMin()).setMax(type.getMax()).setStd(type.getStd());
				m_details.add(detail);
			} else {
				super.visitType(type);
			}
		}
	}

	@Accessors(chain = true, prefix = "m_")
	public class DistributionDetail {

		@Setter
		private String m_ip;

		@Setter
		private long m_totalCount;

		@Setter
		private long m_failCount;

		@Setter
		private double m_failPercent;

		@Setter
		private double m_min;

		@Setter
		private double m_max;

		@Setter
		private double m_avg;

		@Setter
		private double m_std;

		public double getAvg() {
			return m_avg;
		}

		public long getFailCount() {
			return m_failCount;
		}

		public double getFailPercent() {
			return m_failPercent;
		}

		public String getIp() {
			return m_ip;
		}

		public double getMax() {
			return m_max;
		}

		public double getMin() {
			return m_min;
		}

		public double getStd() {
			return m_std;
		}

		public long getTotalCount() {
			return m_totalCount;
		}

	}
}
