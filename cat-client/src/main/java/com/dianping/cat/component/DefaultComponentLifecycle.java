package com.dianping.cat.component;

import com.dianping.cat.component.lifecycle.Disposable;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.component.lifecycle.LogEnabled;
import com.dianping.cat.component.lifecycle.Logger;

public class DefaultComponentLifecycle implements ComponentLifecycle {
	private ComponentContext componentContext;

	private Logger logger;

	public DefaultComponentLifecycle(ComponentContext ctx) {
		componentContext = ctx;
	}

	private Logger getLogger() {
		// lazy load to avoid cyclically dependency resolution
		if (logger == null) {
			logger = componentContext.lookup(Logger.class);
		}

		return logger;
	}

	@Override
	public void onStart(Object component) {
		if (component instanceof LogEnabled) {
			((LogEnabled) component).enableLogging(getLogger());
		}

		if (component instanceof Initializable) {
			((Initializable) component).initialize(componentContext);
		}
	}

	@Override
	public void onStop(Object component) {
		if (component instanceof Disposable) {
			((Disposable) component).dispose();
		}
	}
}
