package com.dianping.cat.message.pipeline;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.configuration.ConfigureManager;

// Component
public class DefaultMessagePipeline extends MessageHandlerAdaptor implements MessagePipeline, Initializable {
	// Inject
	private ConfigureManager configureManager;

	// Inject
	private Logger logger;

	// Inject
	private List<MessageHandler> handlers = new ArrayList<MessageHandler>();

	private MessageHandler tail = new TailHandler();

	@Override
	public void addLast(MessageHandler handler) {
		handlers.add(handler);
	}

	@Override
	public MessageHandlerContext headContext(Object message) {
		return new Context(new Source(message), -1);
	}

	@Override
	public void initialize(ComponentContext ctx) {
		configureManager = ctx.lookup(ConfigureManager.class);
		logger = ctx.lookup(Logger.class);

		List<MessageHandler> handlers = ctx.lookupList(MessageHandler.class);

		for (MessageHandler handler : handlers) {
			this.handlers.add(handler);
		}

		Collections.sort(this.handlers, new Comparator<MessageHandler>() {
			@Override
			public int compare(MessageHandler h1, MessageHandler h2) {
				return h1.getOrder() - h2.getOrder();
			}
		});
	}

	private class Context implements MessageHandlerContext {
		private MessageSource source;

		private int index;

		public Context(MessageSource source, int index) {
			this.source = source;
			this.index = index;
		}

		@Override
		public void fireMessage(Object msg) {
			Context next = next();

			next.handler().handleMessage(next, msg);
		}

		@Override
		public ConfigureManager getConfigureManager() {
			return configureManager;
		}

		@Override
		public Logger getLogger() {
			return logger;
		}

		@Override
		public MessageHandler handler() {
			if (index >= 0 && index < handlers.size()) {
				return handlers.get(index);
			}

			return tail;
		}

		private Context next() {
			return new Context(source, index + 1);
		}

		@Override
		public MessagePipeline pipeline() {
			return DefaultMessagePipeline.this;
		}

		@Override
		public MessageSource source() {
			return source;
		}
	}

	private class Source implements MessageSource {
		private Object message;

		public Source(Object message) {
			this.message = message;
		}

		@Override
		public Object getMessage() {
			return message;
		}

		@Override
		public MessagePipeline pipeline() {
			return DefaultMessagePipeline.this;
		}
	}

	private class TailHandler implements MessageHandler {
		@Override
		public int getOrder() {
			return 0;
		}

		@Override
		public void handleMessage(MessageHandlerContext ctx, Object msg) {
			// do nothing here
		}
	}
}
