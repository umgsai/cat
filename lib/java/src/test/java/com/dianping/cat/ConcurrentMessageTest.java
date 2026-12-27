package com.dianping.cat;

import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageManager;
import com.dianping.cat.message.spi.MessageTree;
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
