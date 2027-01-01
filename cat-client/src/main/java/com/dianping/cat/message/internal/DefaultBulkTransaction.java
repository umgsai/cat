package com.dianping.cat.message.internal;

import com.dianping.cat.message.BulkTransaction;
import com.dianping.cat.message.context.TraceContext;

public class DefaultBulkTransaction extends DefaultTransaction implements BulkTransaction {
	private int success;

	private int failed;

	private long sum;

	public DefaultBulkTransaction(TraceContext ctx, String type, String name) {
		super(ctx, type, name);
	}

	@Override
	public DefaultBulkTransaction addDuration(int success, int failed, long sumOfDurationInMillis) {
		this.success += success;
		this.failed += failed;
		sum += sumOfDurationInMillis;
		return this;
	}

	@Override
	public CharSequence getData() {
		if (success + failed > 0) {
			super.addData("@", success + "," + failed + "," + sum);
		}

		return super.getData();
	}
}
