import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;

import java.io.DataInputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

// Runs in a separate JVM with the consumer's runtime classpath only.
public class ClientProbe {
    public static void main(String[] args) throws Exception {
        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getByName("127.0.0.1"))) {
            server.setSoTimeout(10000);
            Cat.initializeByDomain("client-probe", server.getLocalPort(), 1, "127.0.0.1");
            try (Socket peer = server.accept()) {
                peer.setSoTimeout(10000);
                Transaction transaction = Cat.newTransaction("URL", "/probe/order");
                String id = Cat.getCurrentMessageId();
                Cat.logEvent("Cache", "probe-lookup");
                transaction.setStatus(Transaction.SUCCESS);
                transaction.complete();

                DataInputStream input = new DataInputStream(peer.getInputStream());
                // A heartbeat may arrive before the transaction.
                for (int i = 0; i < 10; i++) {
                    int length = input.readInt();
                    if (length < 3 || length > 1024 * 1024) {
                        throw new AssertionError("Invalid frame length " + length);
                    }
                    byte[] frame = new byte[length];
                    input.readFully(frame);
                    String payload = new String(frame, StandardCharsets.ISO_8859_1);
                    if (!payload.startsWith("NT1")) {
                        throw new AssertionError("Missing NT1 header");
                    }
                    if (payload.contains(id) && payload.contains("/probe/order") && payload.contains("probe-lookup")) {
                        return;
                    }
                }
                throw new AssertionError("Transaction and child event missing from the received frames");
            }
        }
    }
}
