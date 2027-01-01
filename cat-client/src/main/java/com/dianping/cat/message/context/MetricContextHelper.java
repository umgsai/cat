package com.dianping.cat.message.context;

import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.Cat;
import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.message.pipeline.MessagePipeline;

public class MetricContextHelper {
	private static MetricContext metricContext;

	private static AtomicBoolean initialized = new AtomicBoolean();

	private static Timer timer;

	public static MetricContext context() {
		if (!initialized.get()) {
			Cat.getBootstrap().initialize(new ClientConfig());

			ComponentContext context = Cat.getBootstrap().getComponentContext();
			final MessagePipeline pipeline = context.lookup(MessagePipeline.class);

			timer = new Timer(true);
			timer.scheduleAtFixedRate(new TimerTask() {
				@Override
				public void run() {
					// tick every second
					pipeline.headContext(MetricContext.TICK).fireMessage(MetricContext.TICK);
				}
			}, 1000, 1000);

			metricContext = new DefaultMetricContext(pipeline);
			initialized.set(true);
		}

		return metricContext;
	}

	public static void reset() {
		if (timer != null) {
			timer.cancel();
		}

		initialized.set(false);
	}
}
