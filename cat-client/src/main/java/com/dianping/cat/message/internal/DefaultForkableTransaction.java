package com.dianping.cat.message.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.dianping.cat.message.ForkableTransaction;
import com.dianping.cat.message.ForkedTransaction;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.context.TraceContextHelper;

public class DefaultForkableTransaction extends AbstractMessage implements ForkableTransaction {
	private String rootMessageId;

	private String parentMessageId;

	private long durationInMicros;

	private List<Message> children = Collections.synchronizedList(new ArrayList<Message>());

	public DefaultForkableTransaction(String rootMessageId, String parentMessageId) {
		super("Forkable", Thread.currentThread().getName());

		this.rootMessageId = rootMessageId;
		this.parentMessageId = parentMessageId;

		durationInMicros = System.nanoTime() / 1000L;
		setStatus(Message.SUCCESS);
	}

	@Override
	public Transaction addChild(Message message) {
		children.add(message);
		return this;
	}

	@Override
	public synchronized void complete() {
		if (!isCompleted()) {
			long end = System.nanoTime();

			durationInMicros = end / 1000L - durationInMicros;
			super.setCompleted();

			int size = children.size();

			for (int i = 0; i < size; i++) {
				Message child = children.get(i);
				@SuppressWarnings("resource")
				ForkedTransaction forked = (ForkedTransaction) child;

				children.set(i, forked.join());
			}
		}
	}

	@Override
	public void complete(long startInMillis, long endInMillis) {
		setTimestamp(startInMillis);
		setDurationInMillis(endInMillis - startInMillis);

		super.setCompleted();

		if (children != null) {
			for (Message child : children) {
				if (!child.isCompleted() && child instanceof ForkableTransaction) {
					child.complete();
				}
			}
		}

		TraceContextHelper.threadLocal().end(this);
	}

	@Override
	public ForkableTransaction forFork() {
		return this;
	}

	@Override
	public synchronized ForkedTransaction doFork() {
		DefaultForkedTransaction child = new DefaultForkedTransaction(rootMessageId, parentMessageId);

		if (isCompleted()) {
			// NOTES: if root message has already been serialized & sent out,
			// then the parent will NEVER see this child, but this child can see the parent
			children.add(child.join());
		} else {
			children.add(child);
		}

		TraceContextHelper.threadLocal().attach(child);

		return child;
	}

	@Override
	public List<Message> getChildren() {
		return children;
	}

	@Override
	public long getDurationInMicros() {
		if (super.isCompleted()) {
			return durationInMicros;
		} else {
			return 0;
		}
	}

	@Override
	public long getDurationInMillis() {
		if (super.isCompleted()) {
			return durationInMicros / 1000L;
		} else {
			return 0;
		}
	}

	@Override
	public boolean hasChildren() {
		return children != null && !children.isEmpty();
	}

	@Override
	public void setDurationInMillis(long durationInMillis) {
		durationInMicros = durationInMillis * 1000L;
	}
}
