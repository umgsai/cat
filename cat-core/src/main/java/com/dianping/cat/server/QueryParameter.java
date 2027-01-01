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

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class QueryParameter {

	@Getter
	@Setter
	@Accessors(chain = true)
	private String category;

	@Getter
	@Setter
	@Accessors(chain = true)
	private String measurement;

	@Getter
	@Setter
	@Accessors(chain = true)
	private String tags;

	@Getter
	@Setter
	@Accessors(chain = true)
	private MetricType type;

	@Getter
	@Setter
	@Accessors(chain = true)
	private String interval;

	@Getter
	@Setter
	@Accessors(chain = true)
	private Date start;

	@Getter
	@Setter
	@Accessors(chain = true)
	private Date end;

	@Getter
	@Setter
	private String groupBy;

	@Getter
	@Setter
	@Accessors(chain = true)
	private String fillValue = "0";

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
}
