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
package com.dianping.cat.alarm.spi;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

import lombok.Setter;
import lombok.experimental.Accessors;

public class AlertEntity {

	@Setter
	@Accessors(chain = true)
	private Date date;

	@Setter
	@Accessors(chain = true)
	private String type;

	@Setter
	@Accessors(chain = true)
	private String group;

	private AlertLevel level;

	@Setter
	@Accessors(chain = true)
	private String metric;

	@Setter
	@Accessors(chain = true)
	private String content;

	@Setter
	@Accessors(chain = true)
	private String domain;

	@Setter
	private String contactGroup;

	@Setter
	@Accessors(chain = true)
	private Map<String, Object> paras = new HashMap<String, Object>();

	public AlertEntity addPara(String key, Object value) {
		paras.put(key, value);
		return this;
	}

	@Override
	public boolean equals(Object obj) {
		AlertEntity other = (AlertEntity) obj;

		if (group.equals(other.getGroup()) && metric.equals(other.getMetric())) {
			return true;
		} else {
			return false;
		}
	}

	public String getContactGroup() {
		if (contactGroup != null) {
			return contactGroup;
		} else {
			return group;
		}
	}

	public String getContent() {
		return content;
	}

	public Date getDate() {
		return date;
	}

	public String getDomain() {
		if (domain != null) {
			return domain;
		} else {
			return group;
		}
	}

	public String getGroup() {
		return group;
	}

	public String getKey() {
		return level + ":" + type + ":" + group + ":" + metric;
	}

	public AlertLevel getLevel() {
		return level;
	}

	public AlertEntity setLevel(String level) {
		this.level = AlertLevel.findByName(level);
		return this;
	}

	public String getMetric() {
		return metric;
	}

	public Object getPara(String key) {
		return paras.get(key);
	}

	public Map<String, Object> getParas() {
		return paras;
	}

	public AlertType getType() {
		return AlertType.getTypeByName(type);
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = 1;
		result = prime * result + ((group == null) ? 0 : group.hashCode());
		result = prime * result + ((metric == null) ? 0 : metric.hashCode());
		return result;
	}

	public AlertEntity setLevel(AlertLevel level) {
		this.level = level;
		return this;
	}

	@Override
	public String toString() {
		return "AlertEntity [m_date=" + date + ", m_type=" + type + ", m_group=" + group + ", m_level=" + level
								+ ", m_metric=" + metric + "]";
	}

}
