import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.status.StatusExtensionRegister;
import org.junit.Test;

import java.util.Map;

import static org.junit.Assert.*;

public class OfflineClientTest {
    @Test(timeout = 20000)
    public void fullQueuesDoNotBlockBusinessOrShutdown() {
        Cat.initializeByDomain("offline", 1, 1, "127.0.0.1");
        assertTrue(Cat.isInitialized());
        for (int i = 0; i < 8000; i++) {
            Transaction transaction = Cat.newTransaction("URL", "/offline");
            if (i >= 5200) {
                Cat.getManager().getThreadLocalMessageTree().setDiscardPrivate(false);
            }
            transaction.setStatus(Transaction.SUCCESS);
            transaction.complete();
            assertTrue(transaction.isCompleted());
        }
        var collector = StatusExtensionRegister.getInstance().getStatusExtension().stream()
                .filter(extension -> "cat.status".equals(extension.getId())).findFirst().orElseThrow();
        Map<String, String> stats = collector.getProperties();
        assertEquals("7500", stats.get("cat.status.send.queue.size"));
        assertTrue(Long.parseLong(stats.get("cat.status.message.overflowed")) >= 300);
        assertNull(Cat.getManager().getPeekTransaction());
        CatServer.shutdownClient();
        assertEquals("0", collector.getProperties().get("cat.status.send.queue.size"));
    }
}
