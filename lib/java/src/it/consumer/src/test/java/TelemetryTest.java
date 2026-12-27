import ch.qos.logback.classic.LoggerContext;
import com.dianping.cat.Cat;
import com.dianping.cat.analyzer.MetricTagAggregator;
import com.dianping.cat.log4j.CatAppender;
import com.dianping.cat.log4j.Log4j2Appender;
import com.dianping.cat.logback.CatLogbackAppender;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import org.apache.logging.log4j.core.impl.Log4jLogEvent;
import org.apache.logging.log4j.message.SimpleMessage;
import org.junit.AfterClass;
import org.junit.BeforeClass;
import org.junit.Test;

import java.net.ServerSocket;
import java.net.Socket;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.Assert.*;

public class TelemetryTest {
    private static Socket peer;

    @BeforeClass
    public static void start() throws Exception {
        try (ServerSocket listener = CatServer.listen(0)) {
            Cat.initializeByDomain("telemetry", listener.getLocalPort(), 1, "127.0.0.1");
            peer = listener.accept();
        }
    }

    @AfterClass
    public static void stop() throws Exception {
        if (peer != null) {
            peer.close();
        }
    }

    @Test
    public void loggingAdaptersSendErrorsInTheCallingTransaction() throws Exception {
        Transaction transaction = Cat.newTransaction("Service", "log-errors");
        var tree = Cat.getManager().getThreadLocalMessageTree();
        tree.setRootMessageId("root-123");
        tree.setParentMessageId("parent-456");
        String id = Cat.getCurrentMessageId();
        try {
            var legacy = new CatAppender();
            var logger = org.apache.log4j.Logger.getLogger("legacy");
            logger.setAdditivity(false);
            logger.addAppender(legacy);
            try {
                logger.warn("ignored", new IllegalArgumentException());
                logger.error("reload4j", new IllegalStateException("first"));
            } finally {
                logger.removeAppender(legacy);
                legacy.close();
            }
            var log4j = Log4j2Appender.createAppender("test", null, null, null);
            log4j.start();
            try {
                log4j.append(Log4jLogEvent.newBuilder().setLevel(org.apache.logging.log4j.Level.ERROR)
                        .setMessage(new SimpleMessage("log4j2")).setThrown(new IllegalStateException("second")).build());
            } finally {
                log4j.stop();
            }
            var context = new LoggerContext();
            var logback = new CatLogbackAppender();
            logback.setContext(context);
            logback.start();
            try {
                var log = context.getLogger("test");
                log.addAppender(logback);
                log.error("logback", new IllegalStateException("third"));
            } finally {
                logback.stop();
                context.stop();
            }
            transaction.setStatus(Transaction.SUCCESS);
        } finally {
            transaction.complete();
        }
        var received = CatServer.receive(peer, "log-errors", "logs");
        assertEquals(id, received.getMessageId());
        var children = ((Transaction) received.getMessage()).getChildren();
        assertEquals(3, children.size());
        String[] names = {"reload4j", "log4j2", "logback"};
        for (int i = 0; i < names.length; i++) {
            Message event = children.get(i);
            assertEquals("ERROR", event.getStatus());
            assertEquals("java.lang.IllegalStateException", event.getName());
            assertTrue(event.getData().toString().startsWith(names[i] + " "));
        }
    }

    @Test
    public void aggregatesCountsTimersTagsAndSlowCalls() throws Exception {
        // Synchronize with the background uploader at a real window boundary.
        Cat.logMetricForCount("warmup");
        CatServer.receive(peer, "MetricTagAggregator", null);
        MetricTagAggregator.getInstance().setMetricSlowThreshold("latency", 10);
        Cat.logMetricForCount("orders", 2);
        Cat.logMetricForCount("orders", 3);
        Cat.logMetricForDuration("latency", 8);
        Cat.logMetricForDuration("latency", 13);
        Cat.logMetricForDuration("zero", 0);
        var tags = new LinkedHashMap<String, String>();
        tags.put("zone", "east");
        tags.put("route", "checkout");
        Cat.logMetricForCount("tagged", 4, tags);
        Cat.logMetricForCount("tagged", 2, tags.reversed());
        Cat.logMetricForDuration("taggedTime", 7, Map.of("zone", "west"));
        Cat.logMetricForDuration("taggedTime", 12, Map.of("zone", "west"));
        var received = CatServer.receive(peer, "MetricTagAggregator", "metrics");
        var values = ((Transaction) received.getMessage()).getChildren().stream()
                .collect(Collectors.toMap(Message::getName, m -> m.getStatus() + ":" + m.getData()));
        assertEquals(Map.of("orders", "C:5", "latency", "S,C:2,21", "latency.slowCount", "C:1",
                "zero", "S,C:1,0", "tagged", "TC:6,6,route=checkout&zone=east", "taggedTime", "TD:2,19,zone=west"), values);
    }
}
