package com.dianping.cat.message.context;

import java.util.HashSet;
import java.util.Set;
import java.util.Stack;

import com.dianping.cat.message.Event;
import com.dianping.cat.message.ForkedTransaction;
import com.dianping.cat.message.Heartbeat;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.MessageTree;
import com.dianping.cat.message.Trace;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.internal.DefaultEvent;
import com.dianping.cat.message.internal.DefaultHeartbeat;
import com.dianping.cat.message.internal.DefaultMessageTree;
import com.dianping.cat.message.internal.DefaultTrace;
import com.dianping.cat.message.internal.DefaultTransaction;
import com.dianping.cat.message.pipeline.MessagePipeline;

public class DefaultTraceContext implements TraceContext {
	private MessagePipeline pipeline;

	private DefaultMessageTree tree;

	private Stack<Transaction> stack = new Stack<Transaction>();

	private Set<Integer> exceptions = new HashSet<Integer>();

	DefaultTraceContext(MessagePipeline pipeline, MessageIdFactory factory) {
		this.pipeline = pipeline;
		tree = new DefaultMessageTree(factory);
	}

	@Override
	public void add(Message message) {
		if (stack.isEmpty()) {
			tree.setMessage(message);
			deliver(tree);
		} else {
			stack.peek().addChild(message);
		}
	}

	@Override
	public void attach(ForkedTransaction forked) {
		stack.push(forked);
	}

	private void deliver(DefaultMessageTree tree) {
		try {
			pipeline.headContext(tree).fireMessage(tree);
		} finally {
			resetIfIdle();
		}
	}

	private void resetIfIdle() {
		if (stack.isEmpty()) {
			tree.reset();
			exceptions.clear();
		}
	}

	@Override
	public void detach(String rootMessageId, String parentMessageId) {
		Transaction peek = stack.pop();

		if (parentMessageId != null && peek instanceof ForkedTransaction) {
			ForkedTransaction forked = (ForkedTransaction) peek;
			DefaultMessageTree tree = this.tree.copy();

			if (rootMessageId == null) {
				rootMessageId = parentMessageId;
			}

			tree.setRootMessageId(rootMessageId);
			tree.setParentMessageId(parentMessageId);
			tree.setMessageId(forked.getMessageId());
			tree.setMessage(forked);

			deliver(tree);
		} else {
			resetIfIdle();
		}
	}

	@Override
	public void end(Transaction transaction) {
		Transaction child = stack.pop();

		// in case of child transactions are not completed explicitly
		while (transaction != child && !stack.isEmpty()) {
			Transaction parent = stack.pop();

			child = parent;
		}

		if (stack.isEmpty()) {
			deliver(tree);
		}
	}

	@Override
	public MessageTree getMessageTree() {
		return tree;
	}

	@Override
	public boolean hasException(Throwable e) {
		int hash = System.identityHashCode(e);

		if (exceptions.contains(hash)) {
			return true;
		} else {
			exceptions.add(hash);
			return false;
		}
	}

	@Override
	public boolean hasPeekTransaction() {
		return !stack.isEmpty();
	}

	@Override
	public Event newEvent(String type, String name) {
		return new DefaultEvent(this, type, name);
	}

	@Override
	public Event newEvent(String message, Throwable cause) {
		return new DefaultEvent(this, message, cause);
	}

	@Override
	public Heartbeat newHeartbeat(String type, String name) {
		return new DefaultHeartbeat(this, type, name);
	}

	@Override
	public Trace newTrace(String type, String name) {
		return new DefaultTrace(this, type, name);
	}

	@Override
	public Transaction newTransaction(String type, String name) {
		return new DefaultTransaction(this, type, name);
	}

	@Override
	public Transaction peekTransaction() {
		if (stack.isEmpty()) {
			throw new RuntimeException("Stack is empty!");
		} else {
			return stack.peek();
		}
	}

	@Override
	public void start(Transaction transaction) {
		if (stack.isEmpty()) {
			tree.setMessage(transaction);
		} else {
			stack.peek().addChild(transaction);
		}

		stack.push(transaction);
	}
}
