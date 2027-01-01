package com.dianping.cat.message.internal;

import com.dianping.cat.message.BulkEvent;
import com.dianping.cat.message.context.TraceContext;

public class DefaultBulkEvent extends DefaultEvent implements BulkEvent {
	private int success;

	private int failed;

	public DefaultBulkEvent(TraceContext ctx, String type, String name) {
		super(ctx, type, name);
	}

	@Override
	public DefaultBulkEvent addCount(int success, int failed) {
		this.success = success;
		this.failed += failed;
		return this;
	}

	@Override
	public CharSequence getData() {
		if (success + failed > 0) {
			super.addData("@", success + "," + failed);
		}

		return super.getData();
	}

}
