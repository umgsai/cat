package com.dianping.cat.message.internal;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.message.Metric;
import com.dianping.cat.message.MetricBag;
import com.dianping.cat.message.encoder.PlainTextMetricBagEncoder;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;

import lombok.Setter;

public class DefaultMetricBag implements MetricBag {
	@Setter
	private String domain;

	@Setter
	private String hostName;

	@Setter
	private String ipAddress;

	private List<Metric> metrics = new ArrayList<>();

	@Override
	public String getDomain() {
		return domain;
	}

	@Override
	public String getHostName() {
		return hostName;
	}

	@Override
	public String getIpAddress() {
		return ipAddress;
	}

	public List<Metric> getMetrics() {
		return metrics;
	}

	@Override
	public String toString() {
		ByteBuf buf = PooledByteBufAllocator.DEFAULT.buffer(2 * 1024); // 2K

		new PlainTextMetricBagEncoder().encode(this, buf);

		return buf.toString(Charset.forName("utf-8"));
	}
}
