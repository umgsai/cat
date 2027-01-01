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
package com.dianping.cat.alarm.spi.sender;

import java.util.List;

import lombok.Setter;

public class SendMessageEntity {
	private String group;

	private String title;

	private String type;

	@Setter
	private String content;

	private List<String> receivers;

	public SendMessageEntity(String group, String title, String type, String content, List<String> receivers) {
		this.group = group;
		this.title = title;
		this.type = type;
		this.content = content;
		this.receivers = receivers;
	}

	public String getContent() {
		return content;
	}

	public String getGroup() {
		return group;
	}

	public List<String> getReceivers() {
		return receivers;
	}

	public String getReceiverString() {
		StringBuilder builder = new StringBuilder(100);

		for (String receiver : receivers) {
			builder.append(receiver).append(",");
		}

		String tmpResult = builder.toString();
		if (tmpResult.endsWith(",")) {
			return tmpResult.substring(0, tmpResult.length() - 1);
		} else {
			return tmpResult;
		}
	}

	public String getTitle() {
		return title;
	}

	public String getType() {
		return type;
	}

	@Override
	public String toString() {
		return "SendMessageEntity [group=" + group + ", title=" + title + ", type=" + type + ", content="	+ content
								+ ", receivers=" + receivers + "]";
	}

}