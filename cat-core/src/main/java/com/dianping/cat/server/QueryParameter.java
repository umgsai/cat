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
	@Accessors(chain = true, prefix = "m_")
	private String m_category;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private String m_measurement;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private String m_tags;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private MetricType m_type;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private String m_interval;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private Date m_start;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private Date m_end;

	@Setter
	@Accessors(prefix = "m_")
	private String m_groupBy;

	@Setter
	@Accessors(chain = true, prefix = "m_")
	private String m_fillValue = "0";

	public String getCategory() {
		return m_category;
	}

	public Date getEnd() {
		return m_end;
	}

	public String getFillValue() {
		return m_fillValue;
	}

	public String getGroupBy() {
		return m_groupBy;
	}

	public String getInterval() {
		return m_interval;
	}

	public String getMeasurement() {
		return m_measurement;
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

		if (m_tags != null) {
			for (String item : m_tags.split(";")) {
				if (item.length() > 0) {
					tags.add(item);
				}
			}
		}

		return tags;
	}

	public Date getStart() {
		return m_start;
	}

	public String getTags() {
		return m_tags;
	}

	public MetricType getType() {
		return m_type;
	}
}
