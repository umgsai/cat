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

import java.util.HashMap;
import java.util.Map;

import com.dianping.cat.Constants;

import lombok.Getter;
import lombok.Setter;

public class MetricEntity {

	@Getter
	@Setter
	private String category;

	@Getter
	@Setter
	private String measure;

	@Getter
	@Setter
	private long timestamp;

	@Getter
	@Setter
	private Map<String, String> tags = new HashMap<String, String>();

	@Getter
	@Setter
	private Map<String, Object> fields = new HashMap<String, Object>();

	public MetricEntity(String category, String measure, String endPoint, long timestamp) {
		this.category = category;
		this.measure = measure;
		this.timestamp = timestamp;

		tags.put(Constants.END_POINT, endPoint);
	}

	public void addField(String field, Object value) {
		fields.put(field, value);
	}

	public void addFields(Map<String, Object> fields) {
		this.fields.putAll(fields);
	}

	public void addTag(String tag, String value) {
		tags.put(tag, value);
	}

	public void addTags(Map<String, String> tags) {
		this.tags.putAll(tags);
	}

	public String getEndPoint() {
		return tags.get(Constants.END_POINT);
	}

	@Override
	public String toString() {
		return "MetricEntity [m_category=" + category + ", m_measure=" + measure + ", m_timestamp=" + timestamp
								+ ", m_tags=" + tags + ", m_fields=" + fields + "]";
	}
}
