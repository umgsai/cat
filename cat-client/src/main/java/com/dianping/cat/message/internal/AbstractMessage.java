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
package com.dianping.cat.message.internal;

import java.nio.charset.Charset;

import com.dianping.cat.Cat;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.encoder.PlainTextMessageTreeEncoder;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;

import lombok.AccessLevel;
import lombok.Setter;

public abstract class AbstractMessage implements Message {

	@Setter
	private String type;

	@Setter
	private String name;

	protected String status = "unset";

	private long timestampInMillis;

	@Setter(AccessLevel.PROTECTED)
	private CharSequence data;

	private boolean completed;

	public AbstractMessage(String type, String name) {
		this.type = String.valueOf(type);
		this.name = String.valueOf(name);
		timestampInMillis = MilliSecondTimer.currentTimeMillis();
	}

	@Override
	public void addData(String keyValuePairs) {
		if (data == null) {
			data = keyValuePairs;
		} else if (data instanceof StringBuilder) {
			((StringBuilder) data).append('&').append(keyValuePairs);
		} else {
			StringBuilder sb = new StringBuilder(data.length() + keyValuePairs.length() + 16);

			sb.append(data).append('&');
			sb.append(keyValuePairs);
			data = sb;
		}
	}

	@Override
	public void addData(String key, Object value) {
		if (data instanceof StringBuilder) {
			((StringBuilder) data).append('&').append(key).append('=').append(value);
		} else {
			String str = String.valueOf(value);
			int old = data == null ? 0 : data.length();
			StringBuilder sb = new StringBuilder(old + key.length() + str.length() + 16);

			if (data != null) {
				sb.append(data).append('&');
			}

			sb.append(key).append('=').append(str);
			data = sb;
		}
	}

	@Override
	public CharSequence getData() {
		if (data == null) {
			return "";
		} else {
			return data;
		}
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public String getStatus() {
		return status;
	}

	@Override
	public long getTimestamp() {
		return timestampInMillis;
	}

	@Override
	public String getType() {
		return type;
	}

	@Override
	public boolean isCompleted() {
		return completed;
	}

	@Override
	public boolean isSuccess() {
		return Message.SUCCESS.equals(status);
	}

	public void setCompleted() {
		completed = true;
	}

	@Override
	public void setStatus(String status) {
		this.status = status;
	}

	@Override
	public void setStatus(Throwable e) {
		if (this instanceof Transaction) {
			Cat.logError(e);
		}

		status = e.getClass().getName();
	}

	public void setTimestamp(long timestamp) {
		timestampInMillis = timestamp;
	}

	@Override
	public Message success() {
		status = SUCCESS;
		return this;
	}

	@Override
	public String toString() {
		ByteBuf buf = PooledByteBufAllocator.DEFAULT.buffer(10 * 1024); // 10K

		new PlainTextMessageTreeEncoder().encodeMessage(this, buf);

		return buf.toString(Charset.forName("utf-8"));
	}
}
