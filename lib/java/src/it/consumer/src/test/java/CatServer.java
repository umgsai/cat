import com.dianping.cat.Cat;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.io.ChannelManager;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.spi.codec.NativeMessageCodec;
import com.dianping.cat.internal.shaded.io.netty.buffer.Unpooled;
import com.dianping.cat.util.Threads;
import com.sun.net.httpserver.HttpExchange;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

final class CatServer {
    static ServerSocket listen(int port) throws IOException {
        ServerSocket server = new ServerSocket(port, 8, InetAddress.getByName("127.0.0.1"));
        server.setSoTimeout(12000);
        return server;
    }

    static void respond(HttpExchange exchange, String body) throws IOException {
        try (exchange) {
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, data.length);
            exchange.getResponseBody().write(data);
        }
    }

    static void sendAndReceive(Socket peer, String path) throws Exception {
        // accept() can finish before the client publishes the newly connected channel.
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
        while (true) {
            var future = ChannelManager.getInstance().channel();
            if (future != null && peer.getRemoteSocketAddress().equals(future.channel().localAddress())) {
                break;
            }
            assertTrue("Client did not switch to " + path, System.nanoTime() < deadline);
            Thread.sleep(10);
        }
        Transaction transaction = Cat.newTransaction("URL", path);
        String id = Cat.getCurrentMessageId();
        transaction.setStatus(Transaction.SUCCESS);
        transaction.complete();
        assertEquals(id, receive(peer, path, null).getMessageId());
    }

    static MessageTree receive(Socket peer, String transaction, String capture) throws IOException {
        peer.setSoTimeout(8000);
        DataInputStream input = new DataInputStream(peer.getInputStream());
        for (int i = 0; i < 10; i++) {
            int size = input.readInt();
            assertTrue(size > 3 && size < 1024 * 1024);
            byte[] frame = new byte[size + 4];
            ByteBuffer.wrap(frame).putInt(size);
            input.readFully(frame, 4, size);
            var buffer = Unpooled.wrappedBuffer(frame);
            try {
                MessageTree tree = new NativeMessageCodec().decode(buffer);
                if (transaction.equals(tree.getMessage().getName())) {
                    if (capture != null) {
                        Files.write(Path.of("target", capture + ".nt1"), frame);
                    }
                    return tree.copy();
                }
            } finally {
                buffer.release();
            }
        }
        throw new AssertionError("No transaction for " + transaction);
    }

    static void shutdownClient() {
        Threads.ThreadGroupManager workers = Threads.forGroup("cat");
        workers.shutdown();
        workers.awaitTermination(5, TimeUnit.SECONDS);
        assertEquals("CAT workers still running", 0, workers.getThreadGroup().activeCount());
        assertTrue("Netty event loop still running", Thread.getAllStackTraces().keySet().stream()
                .noneMatch(thread -> thread.getName().startsWith("cat-netty-io-") && thread.isAlive()));
    }
}
