package com.dianping.cat.message.context;

import java.util.concurrent.atomic.AtomicBoolean;

import javax.servlet.http.HttpServletRequest;

import com.dianping.cat.Cat;
import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.message.pipeline.MessagePipeline;

public class TraceContextHelper {
	private static final String CAT_MESSAGE_CONTEXT = "CAT_MESSAGE_CONTEXT";

	private static ThreadLocal<TraceContext> threadLocalContext = new ThreadLocal<TraceContext>();

	private static AtomicBoolean initialized = new AtomicBoolean();

	private static MessagePipeline pipeline;

	private static MessageIdFactory messageIdFactory;

	public static String createMessageId() {
		initialize();

		return messageIdFactory.getNextId();
	}

	public static String createMessageId(String domain) {
		initialize();

		if (domain == null) {
			return messageIdFactory.getNextId();
		} else {
			return messageIdFactory.getNextId(domain);
		}
	}

	public static TraceContext extractFrom(HttpServletRequest req) {
		Object ctx = req.getAttribute(CAT_MESSAGE_CONTEXT);

		if (ctx instanceof TraceContext) {
			return (TraceContext) ctx;
		}

		throw new RuntimeException("No MessageContext found in " + req);
	}

	private static void initialize() {
		if (!initialized.get()) {
			Cat.getBootstrap().initialize(new ClientConfig());

			ComponentContext context = Cat.getBootstrap().getComponentContext();

			pipeline = context.lookup(MessagePipeline.class);
			messageIdFactory = context.lookup(MessageIdFactory.class);
			initialized.set(true);
		}
	}

	public static void injectTo(HttpServletRequest req) {
		TraceContext ctx = threadLocal();

		req.setAttribute(CAT_MESSAGE_CONTEXT, ctx);
	}

	public static void reset() {
		threadLocalContext.remove();
		initialized.set(false);
		pipeline = null;
		messageIdFactory = null;
	}

	public static TraceContext threadLocal() {
		initialize();

		TraceContext ctx = threadLocalContext.get();

		if (ctx == null) {
			ctx = new DefaultTraceContext(pipeline, messageIdFactory);

			threadLocalContext.set(ctx);
		}

		return ctx;
	}
}
