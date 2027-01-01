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
package com.dianping.cat.report.page.storage.transform;

import java.util.Set;

import com.dianping.cat.consumer.storage.model.entity.Domain;
import com.dianping.cat.consumer.storage.model.entity.Machine;
import com.dianping.cat.consumer.storage.model.entity.Operation;
import com.dianping.cat.consumer.storage.model.entity.Segment;
import com.dianping.cat.consumer.storage.model.entity.StorageReport;
import com.dianping.cat.consumer.storage.model.transform.BaseVisitor;

public class StorageOperationFilter extends BaseVisitor {

	private StorageReport storageReport;

	private String currentMachine;

	private String currentOperation;

	private String currentDomain;

	private Set<String> operations;

	public StorageOperationFilter(Set<String> ops) {
		operations = ops;
	}

	public StorageReport getStorageReport() {
		return storageReport;
	}

	private void mergeOperation(Operation operation) {
		Operation to = storageReport.findOrCreateMachine(currentMachine).findOrCreateDomain(currentDomain)
								.findOrCreateOperation(currentOperation);

		to.setCount(to.getCount() + operation.getCount());
		to.setLongCount(to.getLongCount() + operation.getLongCount());
		to.setError(to.getError() + operation.getError());
		to.setSum(to.getSum() + operation.getSum());
		to.setAvg(to.getCount() > 0 ? to.getSum() / to.getCount() : 0);
	}

	private void mergeSegment(Segment segment) {
		Segment to = storageReport.findOrCreateMachine(currentMachine).findOrCreateDomain(currentDomain)
								.findOrCreateOperation(currentOperation).findOrCreateSegment(segment.getId());

		to.setCount(to.getCount() + segment.getCount());
		to.setLongCount(to.getLongCount() + segment.getLongCount());
		to.setError(to.getError() + segment.getError());
		to.setSum(to.getSum() + segment.getSum());
		to.setAvg(to.getCount() > 0 ? to.getSum() / to.getCount() : 0);
	}

	@Override
	public void visitDomain(Domain domain) {
		currentDomain = domain.getId();
		super.visitDomain(domain);
	}

	@Override
	public void visitMachine(Machine machine) {
		currentMachine = machine.getId();
		super.visitMachine(machine);
	}

	@Override
	public void visitOperation(Operation operation) {
		if (operations.contains(operation.getId())) {
			currentOperation = operation.getId();

			storageReport.getOps().add(currentOperation);
			mergeOperation(operation);
			super.visitOperation(operation);
		}
	}

	@Override
	public void visitSegment(Segment segment) {
		mergeSegment(segment);
		super.visitSegment(segment);
	}

	@Override
	public void visitStorageReport(StorageReport storageReport) {
		this.storageReport = new StorageReport(storageReport.getId());

		this.storageReport.setName(storageReport.getName()).setType(storageReport.getType())
								.setStartTime(storageReport.getStartTime()).setEndTime(storageReport.getEndTime());
		this.storageReport.getIds().addAll(storageReport.getIds());
		this.storageReport.getIps().addAll(storageReport.getIps());
		super.visitStorageReport(storageReport);
	}

}
