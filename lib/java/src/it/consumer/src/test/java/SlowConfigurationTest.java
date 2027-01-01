import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

import com.dianping.cat.log.CatLogger;

public class SlowConfigurationTest {
    @Test(timeout = 30000)
    public void businessCompletesBeforeLaunchRespondsAndQueuedTransactionReachesRouterTarget() throws Exception {
        var requested = new CountDownLatch(1);
        var allowResponse = new CountDownLatch(1);
        var http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var tcp = CatServer.listen(0); var worker = Executors.newSingleThreadExecutor()) {
            int httpPort = http.getAddress().getPort();
            System.setProperty("CAT_HOST", "127.0.0.1:" + httpPort);
            http.createContext("/cat/s/launch", exchange -> {
                requested.countDown();
                try {
                    allowResponse.await(5, TimeUnit.SECONDS);
                } catch (InterruptedException e) {
                    CatLogger.getInstance().warn("SlowConfigurationTest.businessCompletesBeforeLaunchRespondsAndQueuedTransactionReachesRouterTarget interrupted.", e);
                    Thread.currentThread().interrupt();
                }
                CatServer.respond(exchange, """
                        <config><servers><server ip="127.0.0.1" port="1" http-port="%d"/></servers></config>
                        """.formatted(httpPort));
            });
            http.createContext("/cat/mvc/s/router", exchange ->
                    CatServer.respond(exchange, "{routers=127.0.0.1:" + tcp.getLocalPort() + "}"));
            http.start();
            var business = worker.submit(() -> {
                long start = System.nanoTime();
                Cat.initializeByDomain("slow-config");
                var transaction = Cat.newTransaction("URL", "/before-config");
                String id = Cat.getCurrentMessageId();
                transaction.setStatus(Transaction.SUCCESS);
                transaction.complete();
                System.out.printf("Business transaction completed in %d ms%n",
                        TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
                return id;
            });
            String id;
            try {
                assertTrue(requested.await(10, TimeUnit.SECONDS));
                id = business.get(1, TimeUnit.SECONDS);
                assertNotNull(id);
            } finally {
                allowResponse.countDown();
            }
            try (var peer = tcp.accept()) {
                assertEquals(id, CatServer.receive(peer, "/before-config", null).getMessageId());
            }
        } finally {
            http.stop(0);
            CatServer.shutdownClient();
        }
    }
}
