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

import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import com.dianping.cat.Cat;
import com.dianping.cat.message.Event;
import com.dianping.cat.message.Heartbeat;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Metric;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.context.MetricContextHelper;

import lombok.Setter;

public abstract class MockMessageBuilder {
	private Stack<TransactionHolder> stack = new Stack<TransactionHolder>();

	public final Message build() {
		try {
			return define().build();
		} finally {
			stack.clear();
		}
	}

	public abstract MessageHolder define();

	protected EventHolder e(String type, String name) {
		EventHolder e = new EventHolder(type, name);

		TransactionHolder parent = stack.isEmpty() ? null : stack.peek();

		if (parent != null) {
			e.setTimestampInMicros(parent.getCurrentTimestampInMicros());
		}

		return e;
	}

	protected EventHolder e(String type, String name, String data) {
		EventHolder e = new EventHolder(type, name, data);

		TransactionHolder parent = stack.isEmpty() ? null : stack.peek();

		if (parent != null) {
			e.setTimestampInMicros(parent.getCurrentTimestampInMicros());
		}

		return e;
	}

	protected HeartbeatHolder h(String type, String name) {
		HeartbeatHolder h = new HeartbeatHolder(type, name);

		TransactionHolder parent = stack.isEmpty() ? null : stack.peek();

		if (parent != null) {
			h.setTimestampInMicros(parent.getCurrentTimestampInMicros());
		}

		return h;
	}

	protected MetricHolder m(String name) {
		MetricHolder e = new MetricHolder(name);

		TransactionHolder parent = stack.isEmpty() ? null : stack.peek();

		if (parent != null) {
			e.setTimestampInMicros(parent.getCurrentTimestampInMicros());
		}

		return e;
	}

	protected TransactionHolder t(String type, String name, long durationInMillis) {
		TransactionHolder t = new TransactionHolder(type, name, durationInMillis);
		TransactionHolder parent = stack.isEmpty() ? null : stack.peek();

		if (parent != null) {
			t.setTimestampInMicros(parent.getCurrentTimestampInMicros());
		}

		stack.push(t);
		return t;
	}

	protected TransactionHolder t(String type, String name, String data, long durationInMillis) {
		TransactionHolder t = new TransactionHolder(type, name, data, durationInMillis);
		TransactionHolder parent = stack.isEmpty() ? null : stack.peek();

		if (parent != null) {
			t.setTimestampInMicros(parent.getCurrentTimestampInMicros());
		}

		stack.push(t);
		return t;
	}

	protected static interface MessageHolder {
		Message build();

		long getTimestampInMicros();

		void setTimestampInMicros(long timestampInMicros);
	}

	protected static abstract class AbstractMessageHolder implements MessageHolder {
		private String type;

		private String name;

		private String data;

		@Setter(onMethod_ = @Override)
		private long timestampInMicros;

		@Setter
		private String status = "0";

		public AbstractMessageHolder(String type, String name) {
			this.type = type;
			this.name = name;
		}

		public AbstractMessageHolder(String type, String name, String data) {
			this.type = type;
			this.name = name;
			this.data = data;
		}

		public void addData(String key, String value) {
			if (data == null) {
				data = key + "=" + value;
			} else {
				data = data + "&" + key + "=" + value;
			}
		}

		public String getData() {
			return data;
		}

		public String getName() {
			return name;
		}

		public String getStatus() {
			return status;
		}

		@Override
		public long getTimestampInMicros() {
			return timestampInMicros;
		}

		public long getTimestampInMillis() {
			return timestampInMicros / 1000;
		}

		public String getType() {
			return type;
		}
	}

	public static class EventHolder extends AbstractMessageHolder {
		private DefaultEvent event;

		public EventHolder(String type, String name) {
			super(type, name);
		}

		public EventHolder(String type, String name, String data) {
			super(type, name, data);

		}

		@Override
		public Event build() {
			event = (DefaultEvent) Cat.newEvent(getType(), getName());
			event.setTimestamp(getTimestampInMillis());
			event.setStatus(getStatus());
			event.addData(getData());
			event.complete();
			return event;
		}

		public EventHolder status(String status) {
			setStatus(status);
			return this;
		}
	}

	protected static class HeartbeatHolder extends AbstractMessageHolder {
		private DefaultHeartbeat heartbeat;

		public HeartbeatHolder(String type, String name) {
			super(type, name);
		}

		@Override
		public Heartbeat build() {
			heartbeat = (DefaultHeartbeat) Cat.newHeartbeat(getType(), getName());
			heartbeat.setTimestamp(getTimestampInMillis());
			heartbeat.setStatus(getStatus());
			heartbeat.complete();
			return heartbeat;
		}

		public HeartbeatHolder status(String status) {
			setStatus(status);
			return this;
		}
	}

	protected static class MetricHolder {
		private Metric metric;

		@Setter
		private long timestampInMicros;

		private String name;

		public MetricHolder(String name) {
			this.name = name;
		}

		public Metric build() {
			metric = MetricContextHelper.context().newMetric(name);

			if (metric instanceof DefaultMetric) {
				((DefaultMetric) metric).setTimestamp(timestampInMicros % 1000L);
			}

			return metric;
		}
	}

	protected class TransactionHolder extends AbstractMessageHolder {
		private long durationInMicros;

		private long currentTimestampInMicros;

		private List<MessageHolder> children = new ArrayList<MessageHolder>();

		private DefaultTransaction transaction;

		private long markTimestampInMicros;

		public TransactionHolder(String type, String name, long durationInMicros) {
			super(type, name);

			this.durationInMicros = durationInMicros;
		}

		public TransactionHolder(String type, String name, String data, long durationInMicros) {
			super(type, name, data);

			this.durationInMicros = durationInMicros;
		}

		public TransactionHolder after(long periodInMicros) {
			currentTimestampInMicros += periodInMicros;
			return this;
		}

		public TransactionHolder at(long timestampInMillis) {
			currentTimestampInMicros = timestampInMillis * 1000;
			setTimestampInMicros(currentTimestampInMicros);
			return this;
		}

		@Override
		public Transaction build() {
			transaction = (DefaultTransaction) Cat.newTransaction(getType(), getName());
			transaction.setTimestamp(getTimestampInMillis());

			for (MessageHolder child : children) {
				child.build();
			}

			transaction.setStatus(getStatus());
			transaction.addData(getData());
			transaction.complete();
			transaction.setDurationInMicros(durationInMicros);
			return transaction;
		}

		public TransactionHolder child(MessageHolder child) {
			if (child instanceof TransactionHolder) {
				currentTimestampInMicros += ((TransactionHolder) child).getDurationInMicros();
				stack.pop();
			}

			children.add(child);
			return this;
		}

		public TransactionHolder data(String key, String value) {
			addData(key, value);
			return this;
		}

		public long getCurrentTimestampInMicros() {
			return currentTimestampInMicros;
		}

		public long getDurationInMicros() {
			return durationInMicros;
		}

		public TransactionHolder mark() {
			markTimestampInMicros = currentTimestampInMicros;
			return this;
		}

		public TransactionHolder reset() {
			currentTimestampInMicros = markTimestampInMicros;
			return this;
		}

		@Override
		public void setTimestampInMicros(long timestampInMicros) {
			super.setTimestampInMicros(timestampInMicros);

			currentTimestampInMicros = timestampInMicros;
		}

		public TransactionHolder status(String status) {
			setStatus(status);
			return this;
		}
	}
}
