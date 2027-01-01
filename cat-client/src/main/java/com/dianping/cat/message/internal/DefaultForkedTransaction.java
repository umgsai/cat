package com.dianping.cat.message.internal;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.message.ForkableTransaction;
import com.dianping.cat.message.ForkedTransaction;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.MessageTree;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.context.TraceContext;
import com.dianping.cat.message.context.TraceContextHelper;

import lombok.Setter;

public class DefaultForkedTransaction extends AbstractMessage implements ForkedTransaction {
	private TraceContext traceContext;

	private String rootMessageId;

	private String parentMessageId;

	private long durationInMicros;

	private List<Message> children;

	private AtomicBoolean joined = new AtomicBoolean();

	@Setter(onMethod_ = @Override)
	private String messageId;

	public DefaultForkedTransaction(String rootMessageId, String parentMessageId) {
		super(FORKED, Thread.currentThread().getName());

		traceContext = TraceContextHelper.threadLocal();
		this.rootMessageId = rootMessageId != null ? rootMessageId : parentMessageId;
		this.parentMessageId = parentMessageId;

		durationInMicros = System.nanoTime() / 1000L;
		setStatus(Message.SUCCESS);
	}

	@Override
	public Transaction addChild(Message message) {
		if (children == null) {
			children = new ArrayList<Message>();
		}

		children.add(message);
		return this;
	}

	@Override
	public void close() {
		complete();
	}

	@Override
	public synchronized void complete() {
		if (!isCompleted()) {
			long end = System.nanoTime();

			durationInMicros = end / 1000L - durationInMicros;
			super.setCompleted();

			if (joined.get()) {
				setType(DETACHED);
				traceContext.detach(rootMessageId, parentMessageId);
			} else {
				setType(EMBEDDED);
				traceContext.detach(null, null); // make stack pop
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

		traceContext.end(this);
	}

	@Override
	public ForkableTransaction forFork() {
		MessageTree tree = traceContext.getMessageTree();
		String rootMessageId = tree.getRootMessageId();
		String messageId = tree.getMessageId();
		ForkableTransaction forkable = new DefaultForkableTransaction(rootMessageId, messageId);

		addChild(forkable);
		return forkable;
	}

	@Override
	public List<Message> getChildren() {
		if (children == null) {
			return Collections.emptyList();
		} else {
			return children;
		}
	}

	@Override
	public CharSequence getData() {
		addData("#", messageId);

		return super.getData();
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
	public String getMessageId() {
		return messageId;
	}

	@Override
	public String getParentMessageId() {
		return parentMessageId;
	}

	@Override
	public String getRootMessageId() {
		return rootMessageId;
	}

	@Override
	public boolean hasChildren() {
		return children != null && !children.isEmpty();
	}

	@Override
	public synchronized ForkedTransaction join() {
		joined.set(true);

		if (!isCompleted() && getMessageId() == null) {
			DefaultForkedTransaction forked = new DefaultForkedTransaction(rootMessageId, parentMessageId);
			String messageId = TraceContextHelper.createMessageId();

			setMessageId(messageId);

			forked.setType(DETACHED);
			forked.setName(getName());
			forked.setStatus(Message.SUCCESS);
			forked.setMessageId(messageId);

			return forked;
		} else {
			return this;
		}
	}

	@Override
	public void setDurationInMillis(long durationInMillis) {
		durationInMicros = durationInMillis * 1000L;
	}
}
