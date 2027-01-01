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

import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class DistributeDetailInfo {

	@Getter
	@Setter
	private List<DistributeDetail> items = new LinkedList<DistributeDetail>();

	public void add(DistributeDetail item) {
		items.add(item);
	}

	public List<DistributeDetail> getRequestSortedItems() {
		Collections.sort(items, new Comparator<DistributeDetail>() {
			public int compare(DistributeDetail o1, DistributeDetail o2) {
				return (int) (o2.getRequestSum() - o1.getRequestSum());
			}
		});

		return items;
	}

	public List<DistributeDetail> getDelaySortedItems() {
		Collections.sort(items, new Comparator<DistributeDetail>() {
			public int compare(DistributeDetail o1, DistributeDetail o2) {
				return (int) (o2.getDelayAvg() - o1.getDelayAvg());
			}
		});

		return items;
	}

	public static class DistributeDetail {
		@Getter
		@Setter
		@Accessors(chain = true)
		private int id;

		@Getter
		@Setter
		@Accessors(chain = true)
		private String title;

		@Getter
		@Setter
		@Accessors(chain = true)
		private double requestSum;

		@Getter
		@Setter
		@Accessors(chain = true)
		private double ratio;

		@Getter
		@Setter
		private double delayAvg;

	}

}
