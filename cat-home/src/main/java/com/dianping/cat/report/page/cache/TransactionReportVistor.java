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
package com.dianping.cat.report.page.cache;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.EventType;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;
import com.dianping.cat.consumer.transaction.model.transform.BaseVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TransactionReportVistor extends BaseVisitor {

	private CacheReport cacheReport = new CacheReport();

	@Setter
	private String currentIp;

	private String currentType;

	@Setter
	private EventReport eventReport;

	@Setter
	private String queryName;

	private String sortBy = "missed";

	@Setter
	private String type;

	public CacheReport getCacheReport() {
		return cacheReport;
	}

	private boolean isFit(String queryName, String methodName) {
		String[] args = queryName.split("\\|");

		if (args != null) {
			for (String str : args) {
				if (str.length() > 0 && methodName.toLowerCase().contains(str.trim().toLowerCase())) {
					return true;
				}
			}
		}
		return false;
	}

	public TransactionReportVistor setSortBy(String sortBy) {
		if (sortBy != null) {
			this.sortBy = sortBy;
		}
		return this;
	}

	@Override
	public void visitMachine(Machine machine) {
		if (machine.getIp().equalsIgnoreCase(currentIp)) {
			super.visitMachine(machine);
		}
	}

	@Override
	public void visitName(TransactionName transactionName) {
		String id = transactionName.getId();

		if (StringUtils.isNotEmpty(type)) {
			if (StringUtils.isEmpty(queryName) || isFit(queryName, id)) {
				com.dianping.cat.consumer.event.model.entity.Machine machine = eventReport.findOrCreateMachine(currentIp);
				EventType eventType = machine.findOrCreateType(currentType);

				String arrays[] = id.split(":");
				String categroy = arrays[0];
				String method = "";

				if (arrays.length > 1) {
					method = arrays[1];
				}
				EventName eventName = new EventName();
				if (method.equalsIgnoreCase("get")) {
					eventName = eventType.findOrCreateName(categroy + ":missed");
				}
				cacheReport.addNewNameItem(transactionName, eventName);
			}
		}
	}

	@Override
	public void visitTransactionReport(TransactionReport transactionReport) {
		cacheReport.setSortBy(sortBy);

		super.visitTransactionReport(transactionReport);
		cacheReport.setDomain(transactionReport.getDomain());
		cacheReport.setStartTime(transactionReport.getStartTime());
		cacheReport.setEndTime(transactionReport.getEndTime());
		cacheReport.setIps(transactionReport.getIps());
	}

	@Override
	public void visitType(TransactionType transactionType) {
		String id = transactionType.getId();

		if (id.startsWith("Cache.")) {
			if (StringUtils.isEmpty(type)) {
				currentType = transactionType.getId();
				com.dianping.cat.consumer.event.model.entity.Machine machine = eventReport.findOrCreateMachine(currentIp);
				EventType eventType = machine.findOrCreateType(currentType);
				cacheReport.addNewTypeItem(transactionType, eventType);

				super.visitType(transactionType);
			} else if (id.equalsIgnoreCase(type)) {
				currentType = transactionType.getId();
				super.visitType(transactionType);
			}
		}
	}

}
