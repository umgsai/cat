import com.dianping.cat.Cat;
import org.junit.Test;

import java.net.ServerSocket;
import java.net.Socket;

import static org.junit.Assert.*;

public class RecoveryTest {
    @Test(timeout = 45000)
    public void switchesToBackupAndReturnsToPrimaryAfterRecovery() throws Exception {
        try (ServerSocket backup = CatServer.listen(0)) {
            int port;
            try (ServerSocket primary = CatServer.listen(0)) {
                port = primary.getLocalPort();
                System.setProperty(Cat.CLIENT_CONFIG, """
                        <config mode="client" domain="recovery">
                            <servers>
                                <server ip="127.0.0.1" port="%d" http-port="1"/>
                                <server ip="127.0.0.1" port="%d" http-port="1"/>
                            </servers>
                        </config>""".formatted(port, backup.getLocalPort()));
                Cat.initialize();
                assertTrue(Cat.isInitialized());
                try (Socket peer = primary.accept()) {
                    CatServer.sendAndReceive(peer, "/primary");
                }
            }
            try (Socket peer = backup.accept()) {
                CatServer.sendAndReceive(peer, "/backup");
                try (ServerSocket restored = CatServer.listen(port); Socket reconnected = restored.accept()) {
                    CatServer.sendAndReceive(reconnected, "/restored");
                    assertEquals("backup socket still open after failback", -1, peer.getInputStream().read());
                    CatServer.shutdownClient();
                    assertEquals("client socket still open", -1, reconnected.getInputStream().read());
                }
            }
        }
    }
}
