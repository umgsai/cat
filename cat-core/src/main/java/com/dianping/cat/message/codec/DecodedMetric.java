package com.dianping.cat.message.codec;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.message.Metric;

public final class DecodedMetric implements Metric {
	private final long m_timestamp;

	private final String m_name;

	private final Kind m_kind;

	private final int m_count;

	private final double m_sum;

	private final long m_duration;

	private final String tags;

	DecodedMetric(long timestamp, String name, Kind kind, int count, double sum, long duration, String tags) {
		m_timestamp = timestamp;
		m_name = name;
		m_kind = kind;
		m_count = count;
		m_sum = sum;
		m_duration = duration;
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
		} catch (NumberFormatException ignored) {
			// Invalid metrics must not discard the other messages in this transaction.
		}
		return null;
	}

	public String getTags() {
		return tags;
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
	public int getCount() {
		return m_count;
	}

	@Override
	public long getDuration() {
		return m_duration;
	}

	@Override
	public Kind getKind() {
		return m_kind;
	}

	@Override
	public String getName() {
		return m_name;
	}

	@Override
	public double getSum() {
		return m_sum;
	}

	@Override
	public long getTimestamp() {
		return m_timestamp;
	}

	@Override
	public void sum(int count, double total) {
	}
}
