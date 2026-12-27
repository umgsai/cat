package com.dianping.cat;

import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageManager;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.spi.internal.DefaultMessageStatistics;
import org.junit.BeforeClass;
import org.junit.Test;

import java.util.HashSet;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.Assert.*;

public class ConcurrentMessageTest {
    @BeforeClass
    public static void initialize() {
        Cat.initializeByDomainForce("cat");
    }

    @Test
    public void reusedWorkersStartWithCleanTraceState() throws Exception {
        verifyRequests(Executors.newFixedThreadPool(4));
    }

    @Test
    public void virtualThreadsHaveIndependentTransactions() throws Exception {
        verifyRequests(Executors.newVirtualThreadPerTaskExecutor());
    }

    @Test(timeout = 15000)
    public void completedForkIsEmbeddedAndWorkerCanBeReused() throws Exception {
        Transaction parent = Cat.newTransaction("URL", "fork-embedded");
        var fork = parent.forFork();
        String parentId = Cat.getCurrentMessageId();
        try (var worker = Executors.newSingleThreadExecutor()) {
            var child = worker.submit(() -> {
                try (var task = fork.doFork()) {
                    MessageTree tree = Cat.getManager().getThreadLocalMessageTree();
                    assertEquals(parentId, tree.getParentMessageId());
                    assertEquals(parentId, tree.getRootMessageId());
                    tree.setSessionToken("worker-session");
                    Cat.getManager().setTraceMode(true);
                    Cat.logEvent("Cache", "worker-lookup");
                    return task;
                }
            }).get(5, TimeUnit.SECONDS);
            parent.setStatus(Transaction.SUCCESS);
            parent.complete();
            assertTrue(fork.isCompleted());
            assertSame(child, fork.getChildren().getFirst());
            assertSame(child, child.join());
            assertEquals("Sync.Embedded.ChildThread", child.getName());
            assertEquals("worker-lookup", child.getChildren().getFirst().getName());
            String nextId = worker.submit(() -> trace("after-fork")).get(5, TimeUnit.SECONDS);
            assertNotEquals(parentId, nextId);
        } finally {
            parent.complete();
        }
    }

    @Test(timeout = 10000)
    public void collectingStatisticsWhileSendingPreservesTotals() throws Exception {
        var stats = new DefaultMessageStatistics();
        int messages = 100_000;
        long produced = 0;
        long overflowed = 0;
        long bytes = 0;
        try (var executor = Executors.newSingleThreadExecutor()) {
            var writer = executor.submit(() -> {
                for (int i = 0; i < messages; i++) {
                    stats.onBytes(128);
                    stats.onOverflowed(null);
                }
            });
            boolean done;
            do {
                done = writer.isDone();
                var window = stats.getStatistics();
                produced += window.get("cat.status.message.produced");
                overflowed += window.get("cat.status.message.overflowed");
                bytes += window.get("cat.status.message.bytes");
            } while (!done);
            writer.get();
        }
        assertEquals(messages, produced);
        assertEquals(messages, overflowed);
        assertEquals(128L * messages, bytes);
    }

    private void verifyRequests(ExecutorService workers) throws Exception {
        try (workers) {
            List<Callable<String>> requests = IntStream.range(0, 256)
                    .<Callable<String>>mapToObj(i -> () -> trace("order-" + i)).toList();
            var ids = new HashSet<String>();
            for (var result : workers.invokeAll(requests, 15, TimeUnit.SECONDS)) {
                assertTrue("Duplicate message ID", ids.add(result.get()));
            }
            assertEquals(requests.size(), ids.size());
        }
    }

    private String trace(String name) {
        MessageManager manager = Cat.getManager();
        MessageTree tree = manager.getThreadLocalMessageTree();
        assertEquals(Long.toString(Thread.currentThread().threadId()), tree.getThreadId());
        assertNull(tree.getMessage());
        assertNull(tree.getMessageId());
        assertNull(tree.getParentMessageId());
        assertNull(tree.getRootMessageId());
        assertNull(tree.getSessionToken());
        assertFalse(manager.isTraceMode());
        Transaction parent = Cat.newTransaction("URL", name);
        String id = Cat.getCurrentMessageId();
        assertNotNull(id);
        try {
            tree.setParentMessageId("parent-" + name);
            tree.setRootMessageId("root-" + name);
            tree.setSessionToken(name);
            manager.setTraceMode(true);
            Transaction child = Cat.newTransaction("DB", name);
            Cat.logEvent("Cache", name);
            child.setStatus(Transaction.SUCCESS);
            child.complete();
            assertSame(parent, manager.getPeekTransaction());
            assertSame(child, parent.getChildren().getFirst());
            assertEquals(name, child.getChildren().getFirst().getName());
            assertEquals("root-" + name, tree.getRootMessageId());
            assertEquals(id, Cat.getCurrentMessageId());
            parent.setStatus(Transaction.SUCCESS);
        } finally {
            parent.complete();
        }
        assertNull(manager.getPeekTransaction());
        assertNull(tree.getMessageId());
        assertFalse(manager.isTraceMode());
        return id;
    }
}
