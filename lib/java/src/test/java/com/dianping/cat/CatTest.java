package com.dianping.cat;

import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import org.junit.Before;
import org.junit.Test;

import static org.junit.Assert.*;

public class CatTest {
    @Before
    public void initCat() {
        Cat.initializeByDomainForce("cat");
    }

    @Test
    public void transaction() {
        Transaction transaction = Cat.newTransaction("test", "test");
        transaction.setStatus(Message.SUCCESS);
        transaction.complete();
        assertTrue(transaction.isCompleted());
        assertNull(Cat.getManager().getThreadLocalMessageTree().getMessage());
    }

    @Test
    public void event() {
        Transaction parent = Cat.newTransaction("URL", "/orders");
        try {
            Cat.logEvent("Cache", "lookup");
            assertEquals(1, parent.getChildren().size());
            Message event = parent.getChildren().getFirst();
            assertEquals("lookup", event.getName());
            assertEquals(Message.SUCCESS, event.getStatus());
        } finally {
            parent.complete();
        }
    }

    @Test
    public void metric() {
        Cat.logMetricForCount("myKey", 1);
    }
}
