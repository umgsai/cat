package com.dianping.cat.message.codec;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.message.Metric;

import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public final class DecodedMetric implements Metric {
	@Getter
	private final long timestamp;

	@Getter
	private final String name;

	@Getter
	private final Kind kind;

	@Getter
	private final int count;

	@Getter
	private final double sum;

	@Getter
	private final long duration;

	@Getter
	private final String tags;

	DecodedMetric(long timestamp, String name, Kind kind, int count, double sum, long duration, String tags) {
		this.timestamp = timestamp;
		this.name = name;
		this.kind = kind;
		this.count = count;
		this.sum = sum;
		this.duration = duration;
		this.tags = tags;
	}

	static DecodedMetric fromTransaction(long timestamp, String name, String status, String data) {
		if (StringUtils.isEmpty(name) || data == null || status == null) {
			return null;
		}
		String[] fields = data.split(",", 3);
		boolean tagged = "TC".equals(status) || "TD".equals(status);
		if (tagged && (fields.length != 3 || fields[2].isEmpty())) {
			return null;
		}
		try {
			int count = Integer.parseInt(fields[0]);
			if (count <= 0) {
				return null;
			}
			String tags = tagged ? fields[2] : "";
			if ("C".equals(status) && fields.length == 1 || "TC".equals(status) && Integer.parseInt(fields[1]) == count) {
				return new DecodedMetric(timestamp, name, Kind.COUNT, count, 0, 0, tags);
			}
			if ("S,C".equals(status) && fields.length == 2 || "TD".equals(status)) {
				long duration = Long.parseLong(fields[1]);
				if (duration >= 0) {
					return new DecodedMetric(timestamp, name, Kind.DURATION, count, 0, duration, tags);
				}
			}
		} catch (NumberFormatException failure) {
			// Invalid metrics must not discard the other messages in this transaction.
			log.warn("DecodedMetric.fromTransaction failed.", failure);
		}
		return null;
	}

	@Override
	public void add(Metric metric) {
	}

	@Override
	public void count(int quantity) {
	}

	@Override
	public void duration(int count, long durationInMillis) {
	}

	@Override
	public void sum(int count, double total) {
	}
}
