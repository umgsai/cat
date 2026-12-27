import com.dianping.cat.Cat;
import org.junit.Test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import static org.junit.Assert.*;

public class TcpFallbackTest {
    @Test(timeout = 35000)
    public void discoversLocalTcpServerAfterOfflineStartWithoutAnHttpRouter() throws Exception {
        Path config = Path.of(Cat.getCatHome(), "client.xml");
        assertFalse(Files.exists(config));
        Cat.initializeByDomain("tcp-fallback");
        var service = Cat.getManager().getConfigService();
        assertTrue(service.getServers().isEmpty());
        try (var listener = CatServer.listen(0)) {
            Files.createDirectories(config.getParent());
            Files.writeString(config, """
                    <config><servers>
                        <server ip="127.0.0.1" port="%d" http-port="1"/>
                    </servers></config>
                    """.formatted(listener.getLocalPort()), StandardOpenOption.CREATE_NEW);
            try {
                listener.setSoTimeout(20000);
                try (var peer = listener.accept()) {
                    assertNull(service.getRouters());
                    assertEquals("tcp-fallback", service.getDomain());
                    CatServer.sendAndReceive(peer, "/tcp-only");
                }
            } finally {
                Files.delete(config);
            }
        } finally {
            CatServer.shutdownClient();
        }
    }
}
