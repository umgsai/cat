import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import org.junit.Test;

import java.net.Socket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class ForkJoinTest {
    @Test(timeout = 30000)
    public void unfinishedChildIsReportedSeparatelyWithParentAndRootIds() throws Exception {
        try (var listener = CatServer.listen(0); var worker = Executors.newSingleThreadExecutor()) {
            Cat.initializeByDomain("fork-test", listener.getLocalPort(), 1, "127.0.0.1");
            try (Socket peer = listener.accept()) {
                Transaction parent = Cat.newTransaction("URL", "/fork");
                String parentId = Cat.getCurrentMessageId();
                String rootId = Cat.createMessageId();
                Cat.getManager().getThreadLocalMessageTree().setRootMessageId(rootId);
                var fork = parent.forFork();
                var attached = new CountDownLatch(1);
                var finish = new CountDownLatch(1);
                var result = worker.submit(() -> {
                    try (var child = fork.doFork()) {
                        attached.countDown();
                        assertTrue(finish.await(15, TimeUnit.SECONDS));
                        Cat.logEvent("Cache", "async-lookup");
                        return child.getMessageId();
                    }
                });

                String link;
                try {
                    assertTrue(attached.await(5, TimeUnit.SECONDS));
                    parent.setStatus(Transaction.SUCCESS);
                    parent.complete();
                    var frame = CatServer.receive(peer, "/fork", null);
                    assertEquals(parentId, frame.getMessageId());
                    var group = (Transaction) ((Transaction) frame.getMessage()).getChildren().getFirst();
                    var event = group.getChildren().getFirst();
                    assertEquals("RemoteCall", event.getType());
                    assertEquals("RunAway", event.getName());
                    link = event.getData().toString();
                } finally {
                    finish.countDown();
                }

                String childId = result.get(5, TimeUnit.SECONDS);
                assertNotNull(childId);
                assertNotEquals(parentId, childId);
                assertTrue(link.startsWith(childId + "="));
                var child = CatServer.receive(peer, "Async.Detached.ChildThread", null);
                assertEquals(childId, child.getMessageId());
                assertEquals(parentId, child.getParentMessageId());
                assertEquals(rootId, child.getRootMessageId());
                assertEquals("async-lookup", ((Transaction) child.getMessage()).getChildren().getFirst().getName());
                worker.submit(() -> {
                    var next = Cat.getManager().getThreadLocalMessageTree();
                    assertNull(next.getMessage());
                    assertNull(next.getRootMessageId());
                    assertNull(next.getParentMessageId());
                    assertNull(next.getMessageId());
                }).get(5, TimeUnit.SECONDS);
            } finally {
                CatServer.shutdownClient();
            }
        }
    }
}
