package com.dianping.cat.message;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.message.Metric.Kind;
import com.dianping.cat.message.pipeline.MessageHandler;
import com.dianping.cat.message.pipeline.MessageHandlerAdaptor;
import com.dianping.cat.message.pipeline.MessageHandlerContext;

public class MetricAssert {
	private static Map<String, KindAssert> metrics = new HashMap<>();

	public static void intercept(ComponentContext ctx) {
		ctx.registerComponent(MessageHandler.class, new MessageInterceptor());
	}

	public static KindAssert name(String name) {
		KindAssert ma = metrics.get(name);

		if (ma == null) {
			Assert.fail("No metric found!");
		}

		return ma;
	}

	private static void newMetric(Metric metric) {
		String name = metric.getName();
		KindAssert ma = metrics.get(name);

		if (ma == null) {
			ma = new KindAssert();
			metrics.put(name, ma);
		}

		ma.add(metric);
	}

	public static void reset() {
		metrics.clear();
	}

	public static class KindAssert {
		private Metric metric;

		private void add(Metric metric) {
			if (this.metric == null) {
				this.metric = metric;
			} else if (this.metric.getKind() == metric.getKind()) {
				this.metric.add(metric);
			} else {
				Assert.fail(String.format("Mismatch kind! expected: %s but was: %s", this.metric.getKind(), metric.getKind()));
			}
		}

		public KindAssert count(int count) {
			Assert.assertEquals("count mismatched!", count, metric.getCount());
			return this;
		}

		public KindAssert duration(long duration) {
			Assert.assertEquals("duration mismatched!", duration, metric.getDuration(), 1e-6);
			return this;
		}

		public KindAssert kind(Kind kind) {
			Assert.assertEquals("kind mismatched!", kind, metric.getKind());
			return this;
		}

		public KindAssert sum(double sum) {
			Assert.assertEquals("sum mismatched!", sum, metric.getSum(), 1e-6);
			return this;
		}
	}

	private static class MessageInterceptor extends MessageHandlerAdaptor {
		@Override
		public int getOrder() {
			return 0;
		}

		@Override
		protected void handleMetric(MessageHandlerContext ctx, Metric metric) {
			MetricAssert.newMetric(metric);
		}
	}
}
