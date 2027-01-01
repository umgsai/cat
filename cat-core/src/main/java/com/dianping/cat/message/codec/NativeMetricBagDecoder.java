package com.dianping.cat.message.codec;

import java.nio.charset.StandardCharsets;

import com.dianping.cat.message.Metric;
import com.dianping.cat.message.MetricBag;
import com.dianping.cat.message.internal.DefaultMetricBag;

import io.netty.buffer.ByteBuf;

public class NativeMetricBagDecoder implements MetricBagDecoder {
	@Override
	public MetricBag decode(ByteBuf buf) {
		Context ctx = new Context(buf);
		DefaultMetricBag bag = new DefaultMetricBag();

		decodeHeader(ctx, bag);

		int size = (int) ctx.readInt();

		for (int i = 0; i < size; i++) {
			Metric metric = decodeMetric(ctx);

			bag.getMetrics().add(metric);
		}

		return bag;
	}

	private void decodeHeader(Context ctx, DefaultMetricBag bag) {
		String version = ctx.readVersion();

		if ("NM1".equals(version)) {
			String domain = ctx.readString();
			String hostName = ctx.readString();
			String ipAddress = ctx.readString();

			bag.setDomain(domain);
			bag.setHostName(hostName);
			bag.setIpAddress(ipAddress);
		} else {
			throw new RuntimeException(String.format("Unrecognized version(%s) for binary metric bag!", version));
		}
	}

	private Metric decodeMetric(Context ctx) {
		long timestamp = ctx.readLong();
		String name = ctx.readString();
		String kind = ctx.readString();
		int count = ctx.readInt();
		long sum = ctx.readLong();
		long duration = ctx.readLong();

		return new DecodedMetric(timestamp, name, Metric.Kind.valueOf(kind), count, Double.longBitsToDouble(sum), duration, "");
	}

	private static class Context {
		private ByteBuf buf;

		public Context(ByteBuf buf) {
			this.buf = buf;
		}

		public int readInt() {
			return (int) readVarint(32);
		}

		public long readLong() {
			return readVarint(64);
		}

		public String readString() {
			int readerIndex = buf.readerIndex();
			byte b = buf.getByte(readerIndex);

			if (b == -1) {
				return null;
			} else {
				buf.readerIndex(readerIndex);
			}

			int len = (int) readVarint(32);

			if (len == 0) {
				return "";
			}

			byte[] data = new byte[len];

			buf.readBytes(data, 0, len);
			return new String(data, 0, len, StandardCharsets.UTF_8);
		}

		private long readVarint(int length) {
			int shift = 0;
			long result = 0;

			while (shift < length) {
				final byte b = buf.readByte();
				result |= (long) (b & 0x7F) << shift;
				if ((b & 0x80) == 0) {
					return result;
				}
				shift += 7;
			}

			throw new RuntimeException("Malformed variable int " + length + "!");
		}

		public String readVersion() {
			byte[] bytes = new byte[3];

			buf.readBytes(bytes);

			return new String(bytes);
		}
	}

}
