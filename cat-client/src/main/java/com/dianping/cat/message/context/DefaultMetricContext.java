package com.dianping.cat.message.context;

import com.dianping.cat.message.Metric;
import com.dianping.cat.message.internal.DefaultMetric;
import com.dianping.cat.message.pipeline.MessagePipeline;

public class DefaultMetricContext implements MetricContext {
	private MessagePipeline pipeline;

	public DefaultMetricContext(MessagePipeline pipeline) {
		this.pipeline = pipeline;
	}

	@Override
	public Metric newMetric(String name) {
		return new DefaultMetric(this, name);
	}

	@Override
	public void add(Metric metric) {
		pipeline.headContext(metric).fireMessage(metric);
	}
}
