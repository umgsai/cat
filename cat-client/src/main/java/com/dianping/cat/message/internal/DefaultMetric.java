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

import com.dianping.cat.message.Metric;
import com.dianping.cat.message.context.MetricContext;

import lombok.Setter;

public class DefaultMetric implements Metric {
	private MetricContext metricContext;

	private String name;

	@Setter
	private long timestamp;

	private Kind kind;

	private int count;

	private double sum;

	private long duration;

	public DefaultMetric(MetricContext ctx, String name) {
		metricContext = ctx;
		this.name = name;
		timestamp = System.currentTimeMillis();
	}

	@Override
	public void count(int quantity) {
		kind = Kind.COUNT;
		count += quantity;
		metricContext.add(this);
	}

	@Override
	public void duration(int quantity, long durationInMillis) {
		kind = Kind.DURATION;
		count += quantity;
		duration += durationInMillis;
		metricContext.add(this);
	}

	@Override
	public int getCount() {
		return count;
	}

	@Override
	public long getDuration() {
		return duration;
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public long getTimestamp() {
		return timestamp;
	}

	@Override
	public double getSum() {
		return sum;
	}

	@Override
	public Kind getKind() {
		return kind;
	}

	@Override
	public void sum(int count, double sum) {
		kind = Kind.SUM;
		this.count += count;
		this.sum += sum;
		metricContext.add(this);
	}

	@Override
	public String toString() {
		return String.format("Metric(type=%s, count=%s, total=%s, duration=%s)", kind, count, sum, duration);
	}

	@Override
	public void add(Metric metric) {
		count += metric.getCount();
		sum += metric.getSum();
		duration += metric.getDuration();
	}
}