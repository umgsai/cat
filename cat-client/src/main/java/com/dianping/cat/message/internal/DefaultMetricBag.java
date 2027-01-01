package com.dianping.cat.message.internal;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.message.Metric;
import com.dianping.cat.message.MetricBag;
import com.dianping.cat.message.encoder.PlainTextMetricBagEncoder;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;

import lombok.Getter;
import lombok.Setter;

public class DefaultMetricBag implements MetricBag {
	@Getter
	@Setter
	private String domain;

	@Getter
	@Setter
	private String hostName;

	@Getter
	@Setter
	private String ipAddress;

	@Getter
	private List<Metric> metrics = new ArrayList<>();

	@Override
	public String toString() {
		ByteBuf buf = PooledByteBufAllocator.DEFAULT.buffer(2 * 1024); // 2K

		new PlainTextMetricBagEncoder().encode(this, buf);

		return buf.toString(Charset.forName("utf-8"));
	}
}
