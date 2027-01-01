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
package com.dianping.cat.server;

import java.util.Date;
import java.util.LinkedList;
import java.util.List;

import lombok.Setter;
import lombok.experimental.Accessors;

public class QueryParameter {

	@Setter
	@Accessors(chain = true)
	private String category;

	@Setter
	@Accessors(chain = true)
	private String measurement;

	@Setter
	@Accessors(chain = true)
	private String tags;

	@Setter
	@Accessors(chain = true)
	private MetricType type;

	@Setter
	@Accessors(chain = true)
	private String interval;

	@Setter
	@Accessors(chain = true)
	private Date start;

	@Setter
	@Accessors(chain = true)
	private Date end;

	@Setter
	private String groupBy;

	@Setter
	@Accessors(chain = true)
	private String fillValue = "0";

	public String getCategory() {
		return category;
	}

	public Date getEnd() {
		return end;
	}

	public String getFillValue() {
		return fillValue;
	}

	public String getGroupBy() {
		return groupBy;
	}

	public String getInterval() {
		return interval;
	}

	public String getMeasurement() {
		return measurement;
	}

	public String getSqlTags() {
		String tag = "";
		List<String> tags = splitTags();

		if (!tags.isEmpty()) {
			tag = String.join(" AND ", tags) + " AND ";
		}

		return tag;
	}

	private List<String> splitTags() {
		List<String> tags = new LinkedList<String>();

		if (this.tags != null) {
			for (String item : this.tags.split(";")) {
				if (item.length() > 0) {
					tags.add(item);
				}
			}
		}

		return tags;
	}

	public Date getStart() {
		return start;
	}

	public String getTags() {
		return tags;
	}

	public MetricType getType() {
		return type;
	}
}
