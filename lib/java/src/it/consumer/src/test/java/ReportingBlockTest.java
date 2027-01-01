import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.status.StatusExtensionRegister;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.net.SocketTimeoutException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static org.junit.Assert.*;

import com.dianping.cat.log.CatLogger;

public class ReportingBlockTest {
    @Test(timeout = 30000)
    public void blockDiscardsQueuedTransactionsAndAllowsFreshOnesAfterUnblock() throws Exception {
        var queued = new CountDownLatch(1);
        var block = new AtomicBoolean(true);
        var http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var tcp = CatServer.listen(0)) {
            http.createContext("/cat/mvc/s/router", exchange -> {
                try {
                    queued.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    CatLogger.getInstance().warn("ReportingBlockTest.blockDiscardsQueuedTransactionsAndAllowsFreshOnesAfterUnblock interrupted.", e);
                    Thread.currentThread().interrupt();
                }
                CatServer.respond(exchange, "{routers=127.0.0.1:" + tcp.getLocalPort()
                        + ";, block=" + block.get() + ", startTransactionTypes=Cache., matchTransactionTypes=SQL}");
            });
            http.start();
            Cat.initializeByDomain("block-check", tcp.getLocalPort(), http.getAddress().getPort(), "127.0.0.1");
            var service = Cat.getManager().getConfigService();
            var status = StatusExtensionRegister.getInstance().getStatusExtension().stream()
                    .filter(item -> "cat.status".equals(item.getId())).findFirst().orElseThrow();
            complete("URL", "/before-block");
            assertEquals("1", status.getProperties().get("cat.status.send.queue.size"));
            queued.countDown();
            try (var peer = tcp.accept()) {
                assertTrue(service.isMessageBlock());
                assertFalse(Cat.isEnabled());
                peer.setSoTimeout(500);
                assertThrows(SocketTimeoutException.class, () -> peer.getInputStream().read());
                assertEquals("0", status.getProperties().get("cat.status.send.queue.size"));

                block.set(false);
                service.refreshConfig();
                assertTrue(Cat.isEnabled());
                CatServer.sendAndReceive(peer, "/after-unblock");
                complete("SQL", "pending-query");
                assertEquals("1", status.getProperties().get("cat.status.send.atomic.queue.size"));
                block.set(true);
                service.refreshConfig();
                assertTrue(service.isMessageBlock());
                assertEquals("0", status.getProperties().get("cat.status.send.atomic.queue.size"));
                CatServer.shutdownClient();
                assertEquals("Data sent during blocked shutdown", -1, peer.getInputStream().read());
            }
        } finally {
            queued.countDown();
            http.stop(0);
        }
    }

    private void complete(String type, String name) {
        var transaction = Cat.newTransaction(type, name);
        transaction.setStatus(Transaction.SUCCESS);
        transaction.complete();
    }
}
