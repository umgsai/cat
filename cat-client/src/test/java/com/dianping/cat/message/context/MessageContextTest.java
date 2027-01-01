package com.dianping.cat.message.context;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.After;
import org.junit.Assert;
import org.junit.Before;
import org.junit.Test;

import com.dianping.cat.Cat;
import com.dianping.cat.Cat.PropertyContext;
import com.dianping.cat.CatClientTestSupport;
import com.dianping.cat.message.ForkableTransaction;
import com.dianping.cat.message.ForkedTransaction;
import com.dianping.cat.message.MessageAssert;
import com.dianping.cat.message.MessageTree;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.pipeline.MessageHandler;
import com.dianping.cat.message.pipeline.MessageHandlerAdaptor;
import com.dianping.cat.message.pipeline.MessageHandlerContext;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class MessageContextTest extends CatClientTestSupport {
	@Before
	public void interceptMessages() {
		MessageAssert.intercept(componentContext());
	}

	@After
	public void clearMessages() {
		MessageAssert.reset();
	}

	@Test
	public void testInstrument() {
		int index = 1;
		TraceContext ctx = TraceContextHelper.threadLocal();
		Transaction t = ctx.newTransaction("TransactionType", "TransactionName-" + (index++));

		try {
			Transaction t2 = ctx.newTransaction("TransactionType", "TransactionName-" + (index++));

			ctx.newEvent("EventType", "EventName-" + (index++)).success().complete();
			ctx.newEvent("EventType", "EventName-" + (index++)).success().complete();
			ctx.newEvent("EventType", "EventName-" + (index++)).success().complete();

			t2.success().complete();

			ctx.newEvent("EventType", "EventName-" + (index++)).success().complete();
			ctx.newEvent("EventType", "EventName-" + (index++)).success().complete();
			ctx.newEvent("EventType", "EventName-" + (index++)).success().complete();

			ctx.newHeartbeat("HeartbeatType", "HeartbeatName-" + (index++)).success().complete();
			ctx.newHeartbeat("HeartbeatType", "HeartbeatName-" + (index++)).success().complete();

			ctx.newTrace("OrderService", "placeOrder").success().complete();

			t.success();
		} catch (Exception e) {
			log.warn("MessageContextTest.testInstrument failed.", e);
			t.setStatus(e);
		} finally {
			t.complete();
		}
	}

	@Test
	public void testAsyncContext() throws Exception {
		try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
			Thread first = runRequest(pool, "orders", "root-1", "parent-1");
			Thread second = runRequest(pool, "inventory", "root-2", "parent-2");
			Assert.assertSame(first, second);
		}
	}

	private Thread runRequest(ExecutorService pool, String name, String rootId, String parentId) throws Exception {
		Transaction parent = Cat.newTransaction("URL", name);
		MessageTree source = TraceContextHelper.threadLocal().getMessageTree();
		source.setRootMessageId(rootId);
		source.setMessageId(parentId);
		PropertyContext request = new PropertyContext(name);
		Cat.logRemoteCallClient(request);
		parent.success().complete();
		String childId = MessageAssert.transaction().childEvent(0).event().getData().toString();
		Assert.assertFalse(childId.isEmpty());

		return pool.submit(() -> {
			assertIdle();
			Cat.logRemoteCallServer(request);
			TraceContextHelper.threadLocal().getMessageTree().setSessionToken(name);
			Transaction child = Cat.newTransaction("Service", name);
			Cat.logEvent("Cache", name);
			child.success().complete();

			MessageAssert.header().rootMessageId(rootId).parentMessageId(parentId).messageId(childId).sessionToken(name);
			MessageAssert.transaction().type("Service").name(name).complete().childEvent(0).name(name);
			assertIdle();
			return Thread.currentThread();
		}).get(5, TimeUnit.SECONDS);
	}

	@Test
	public void deduplicatesExceptionsWithinEachRequest() {
		Exception shared = new IllegalStateException("unavailable");
		for (String name : new String[] { "orders", "inventory" }) {
			Transaction request = Cat.newTransaction("Service", name);
			MessageTree tree = TraceContextHelper.threadLocal().getMessageTree();
			tree.setMessageId(name);
			tree.setSessionToken(name);
			Cat.logError(shared);
			try (ForkedTransaction nested = request.forFork().doFork()) {
				Cat.logEvent("Task", name);
			}
			Assert.assertSame(request, TraceContextHelper.threadLocal().peekTransaction());
			request.setStatus(shared);
			request.complete();

			MessageAssert.header().messageId(name).sessionToken(name);
			Assert.assertEquals(1, MessageAssert.transaction().name(name).childEvents().size());
		}
	}

	@Test
	public void clearsEmbeddedAndDetachedTasksOnTheSameWorker() throws Exception {
		try (ExecutorService pool = Executors.newSingleThreadExecutor()) {
			Transaction parent = Cat.newTransaction("URL", "orders");
			MessageTree source = TraceContextHelper.threadLocal().getMessageTree();
			source.setRootMessageId("root");
			source.setMessageId("parent");
			ForkableTransaction tasks = parent.forFork();

			pool.submit(() -> runTask(tasks, "early")).get(5, TimeUnit.SECONDS);
			parent.success().complete();
			MessageAssert.transaction().childTransaction(0).childTransaction(0).type(ForkedTransaction.EMBEDDED)
			      .childEvent(0).name("early");

			pool.submit(() -> runTask(tasks, "late")).get(5, TimeUnit.SECONDS);
			MessageAssert.header().rootMessageId("root").parentMessageId("parent").sessionToken("late");
			MessageAssert.transaction().type(ForkedTransaction.DETACHED).childEvent(0).name("late");
		}
	}

	private void runTask(ForkableTransaction tasks, String name) {
		assertIdle();
		try (ForkedTransaction task = tasks.doFork()) {
			TraceContextHelper.threadLocal().getMessageTree().setSessionToken(name);
			Cat.logEvent("Task", name);
		}
		assertIdle();
	}

	@Test
	public void clearsContextWhenDeliveryFails() {
		IllegalStateException failure = new IllegalStateException("delivery failed");
		componentContext().registerComponent(MessageHandler.class, new MessageHandlerAdaptor() {
			@Override
			protected void handleMessageTree(MessageHandlerContext ctx, MessageTree tree) {
				throw failure;
			}
		});
		Transaction request = Cat.newTransaction("Service", "orders");
		MessageTree tree = TraceContextHelper.threadLocal().getMessageTree();
		tree.setRootMessageId("root");
		tree.setParentMessageId("parent");
		tree.setSessionToken("orders");
		Assert.assertSame(failure, Assert.assertThrows(IllegalStateException.class, request::complete));
		assertIdle();
	}

	private void assertIdle() {
		TraceContext context = TraceContextHelper.threadLocal();
		MessageTree tree = context.getMessageTree();
		Assert.assertFalse(context.hasPeekTransaction());
		Assert.assertNull(tree.getMessage());
		Assert.assertNull(tree.getRootMessageId());
		Assert.assertNull(tree.getParentMessageId());
		Assert.assertNull(tree.getSessionToken());
	}
}
