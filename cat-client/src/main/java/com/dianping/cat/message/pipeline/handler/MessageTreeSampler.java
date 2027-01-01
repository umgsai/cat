package com.dianping.cat.message.pipeline.handler;

import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.configuration.ConfigureManager;
import com.dianping.cat.configuration.ConfigureProperty;
import com.dianping.cat.message.MessageTree;
import com.dianping.cat.message.pipeline.MessageHandlerAdaptor;
import com.dianping.cat.message.pipeline.MessageHandlerContext;

// Component
public class MessageTreeSampler extends MessageHandlerAdaptor implements Initializable {
	public static final String ID = "message-tree-sampler";

	// Inject
	private ConfigureManager configureManager;

	@Override
	public int getOrder() {
		return 200;
	}

	@Override
	protected void handleMessageTree(MessageHandlerContext ctx, MessageTree tree) {
		boolean blocked = configureManager.getBooleanProperty(ConfigureProperty.BLOCKED, false);

		if (blocked) {
			// stop here
		} else {
			super.handleMessageTree(ctx, tree);
		}
	}

	@Override
	public void initialize(ComponentContext ctx) {
		configureManager = ctx.lookup(ConfigureManager.class);
	}
}
