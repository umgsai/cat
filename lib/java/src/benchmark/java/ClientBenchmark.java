import com.dianping.cat.Cat;
import com.dianping.cat.internal.shaded.io.netty.buffer.PooledByteBufAllocator;
import com.dianping.cat.internal.shaded.io.netty.util.ResourceLeakDetector;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.util.Threads;
import com.sun.management.ThreadMXBean;
import com.sun.net.httpserver.HttpServer;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.lang.management.ManagementFactory;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Run in a fresh JVM against a packaged cat-client JAR. */
public class ClientBenchmark {
    private static final int COUNT = 30_000;
    private static final int WINDOW = 256;
    private static final ThreadMXBean THREADS = ManagementFactory.getPlatformMXBean(ThreadMXBean.class);

    public static void main(String[] args) throws Exception {
        System.setProperty("devMode", "true");
        System.setProperty("CAT_HOME", "lib/java/target/benchmark");
        if (Boolean.getBoolean("checkLeaks")) {
            ResourceLeakDetector.setLevel(ResourceLeakDetector.Level.PARANOID);
        }
        InetAddress loopback = InetAddress.getByName("127.0.0.1");
        HttpServer router = HttpServer.create(new InetSocketAddress(loopback, 0), 0);
        try (ServerSocket server = new ServerSocket(0, 1, loopback)) {
            byte[] config = ("{routers=127.0.0.1:" + server.getLocalPort() + "}").getBytes(StandardCharsets.UTF_8);
            router.createContext("/cat/mvc/s/router", exchange -> {
                try (exchange) {
                    exchange.sendResponseHeaders(200, config.length);
                    exchange.getResponseBody().write(config);
                }
            });
            router.start();
            server.setSoTimeout(10_000);
            Cat.initializeByDomain("benchmark", server.getLocalPort(), router.getAddress().getPort(), "127.0.0.1");
            try (Socket peer = server.accept()) {
                peer.setSoTimeout(10_000);
                var input = new DataInputStream(new BufferedInputStream(peer.getInputStream()));
                long sender = Thread.getAllStackTraces().keySet().stream()
                        .filter(t -> t.getName().endsWith("netty-tcp-data-sender"))
                        .findFirst().orElseThrow().threadId();
                for (int round = 0; round <= 5; round++) {
                    measure(input, sender, round);
                }
            } finally {
                var workers = Threads.forGroup("cat");
                workers.shutdown();
                workers.awaitTermination(5, TimeUnit.SECONDS);
            }
        } finally {
            router.stop(0);
        }
    }

    private static void measure(DataInputStream input, long sender, int round) throws Exception {
        var pending = new ArrayBlockingQueue<Long>(WINDOW);
        long[] latency = new long[COUNT];
        try (var receiver = Executors.newSingleThreadExecutor()) {
            var delivery = receiver.submit(() -> {
                byte[] bytes = new byte[1024 * 1024];
                for (int i = 0; i < COUNT; ) {
                    int length = input.readInt();
                    if (length < 3 || length > bytes.length) {
                        throw new AssertionError("Invalid frame length " + length);
                    }
                    input.readFully(bytes, 0, length);
                    long received = System.nanoTime();
                    String frame = new String(bytes, 0, length, StandardCharsets.ISO_8859_1);
                    if (frame.contains("/benchmark")) {
                        if (!frame.startsWith("NT1") || !frame.contains("seq=" + (round * COUNT + i) + "&")) {
                            throw new AssertionError("Unexpected frame at index " + i);
                        }
                        latency[i++] = received - pending.remove();
                    }
                }
                return System.nanoTime();
            });
            long allocated = THREADS.getThreadAllocatedBytes(sender);
            long start = System.nanoTime();
            for (int i = 0; i < COUNT; i++) {
                if (!pending.offer(System.nanoTime(), 10, TimeUnit.SECONDS)) {
                    delivery.get(1, TimeUnit.SECONDS);
                    throw new AssertionError("Delivery stalled at index " + i);
                }
                Transaction tx = Cat.newTransaction("URL", "/benchmark");
                tx.addData("seq=" + (round * COUNT + i) + "&");
                Cat.logEvent("Cache", "hit");
                tx.setStatus(Transaction.SUCCESS);
                tx.complete();
            }
            long elapsed = delivery.get(30, TimeUnit.SECONDS) - start;
            long bytes = THREADS.getThreadAllocatedBytes(sender) - allocated;
            Arrays.sort(latency);
            System.gc();
            long heap = ManagementFactory.getMemoryMXBean().getHeapMemoryUsage().getUsed();
            var pool = PooledByteBufAllocator.DEFAULT.metric();
            System.out.printf(Locale.ROOT, "BENCH round=%d received=%d frames/s=%.0f p50_us=%d p95_us=%d p99_us=%d "
                            + "sender_B/frame=%d heap_KiB=%d pooled_heap_KiB=%d pooled_direct_KiB=%d%n",
                    round, COUNT, COUNT * 1e9 / elapsed, latency[COUNT / 2 - 1] / 1000,
                    latency[COUNT * 95 / 100 - 1] / 1000, latency[COUNT * 99 / 100 - 1] / 1000,
                    bytes / COUNT, heap / 1024, pool.usedHeapMemory() / 1024, pool.usedDirectMemory() / 1024);
        }
    }
}
