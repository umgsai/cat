import com.dianping.cat.Cat;
import com.dianping.cat.configuration.client.transform.DefaultSaxParser;
import com.sun.net.httpserver.HttpServer;
import org.junit.Test;

import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.Assert.*;

public class RouterRecoveryTest {
    @Test(timeout = 30000)
    public void usesAndCachesValidRoutesAndRetainsThemOnInvalidUpdates() throws Exception {
        var http = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        try (var tcp = CatServer.listen(0)) {
            String address = "127.0.0.1:" + tcp.getLocalPort();
            var routes = new AtomicReference<>("missing-port;" + address + ";127.0.0.2:bad;127.0.0.3:65536;");
            http.createContext("/cat/mvc/s/router", exchange ->
                    CatServer.respond(exchange, "{routers=" + routes.get() + "}"));
            http.start();
            int httpPort = http.getAddress().getPort();
            Cat.initializeByDomain("router-recovery", 1, httpPort, "127.0.0.1");
            try (var peer = tcp.accept()) {
                CatServer.sendAndReceive(peer, "/mixed-routers");
                var service = Cat.getManager().getConfigService();
                String active = service.getRouters();
                assertEquals(address, active.replaceFirst(";$", ""));
                Path cache = Path.of(Cat.getCatHome(), "client_cache.xml");
                String xml = Files.readString(cache);
                var servers = DefaultSaxParser.parse(xml).getServers();
                assertEquals(1, servers.size());
                assertEquals(tcp.getLocalPort(), servers.getFirst().getPort());
                assertEquals(httpPort, servers.getFirst().getHttpPort());

                routes.set(":2280;127.0.0.1:0;127.0.0.2:-1;127.0.0.3:65536;");
                service.refreshConfig();
                assertEquals(active, service.getRouters());
                assertEquals(xml, Files.readString(cache));
                CatServer.sendAndReceive(peer, "/after-invalid-update");
            }
        } finally {
            http.stop(0);
            CatServer.shutdownClient();
        }
    }
}
