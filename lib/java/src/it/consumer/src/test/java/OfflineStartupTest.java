import com.dianping.cat.Cat;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;
import org.springframework.boot.web.server.servlet.context.AnnotationConfigServletWebServerApplicationContext;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class OfflineStartupTest {
    @Test(timeout = 45000)
    public void businessServesRequestsWhileOfflineAndReportsAfterConfigReturns() throws Exception {
        Path config = Path.of(Cat.getCatHome(), "client.xml");
        assertFalse(Files.exists(config));
        assertEquals("127.0.0.1:1", System.getProperty("CAT_HOST"));
        long start = System.nanoTime();
        Cat.initializeByDomain("offline-startup");
        long initMillis = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
        assertTrue("CAT initialization took " + initMillis + " ms", initMillis < 10000);
        assertTrue(Cat.isInitialized());
        var service = Cat.getManager().getConfigService();
        assertTrue(service.getServers().isEmpty());
        assertNull(service.getRouters());

        try (var app = new AnnotationConfigServletWebServerApplicationContext(BootHttpTest.Application.class);
             HttpClient client = HttpClient.newHttpClient()) {
            String url = "http://127.0.0.1:" + app.getWebServer().getPort() + "/orders";
            var response = BootHttpTest.get(client, url);
            assertEquals(200, response.statusCode());
            assertEquals("ok", response.body());
            assertTrue(response.headers().firstValue("X-CAT-ROOT-ID").isPresent());
            System.out.printf("Offline CAT init %d ms, first successful HTTP request after %d ms%n",
                    initMillis, TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start));
            restoreReporting(config);
            String server = BootHttpTest.get(client, url).headers().firstValue("X-CAT-SERVER").orElseThrow();
            assertEquals("127.0.0.1:" + service.getServers().getFirst().getHttpPort(), server);
        } finally {
            CatServer.shutdownClient();
        }
    }

    private void restoreReporting(Path config) throws Exception {
        try (var listener = CatServer.listen(0)) {
            HttpServer router = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
            String address = "127.0.0.1:" + listener.getLocalPort();
            router.createContext("/cat/mvc/s/router", exchange -> {
                try (exchange) {
                    byte[] body = ("{routers=" + address + "}").getBytes(StandardCharsets.UTF_8);
                    exchange.sendResponseHeaders(200, body.length);
                    exchange.getResponseBody().write(body);
                }
            });
            Files.createDirectories(config.getParent());
            Files.writeString(config, """
                    <config><servers><server ip="127.0.0.1" port="%d" http-port="%d"/></servers></config>
                    """.formatted(listener.getLocalPort(), router.getAddress().getPort()), StandardOpenOption.CREATE_NEW);
            try {
                router.start();
                var service = Cat.getManager().getConfigService();
                assertEquals("offline-startup", service.getDomain());
                listener.setSoTimeout(20000);
                try (var peer = listener.accept()) {
                    assertEquals(address, service.getRouters());
                    CatServer.sendAndReceive(peer, "/recovered");
                }
            } finally {
                router.stop(0);
                Files.delete(config);
            }
        }
    }
}
