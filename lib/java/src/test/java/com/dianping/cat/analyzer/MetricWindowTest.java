package com.dianping.cat.analyzer;

import org.junit.Test;

import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.Assert.*;

public class MetricWindowTest {
    @Test(timeout = 15000)
    public void concurrentRotationKeepsEveryTimerInExactlyOneWindow() throws Exception {
        var aggregator = new MetricTagAggregator();
        var started = new CountDownLatch(4);
        var rotate = new CountDownLatch(1);
        var writers = new ArrayList<Future<?>>();
        long total = 0;
        try (var pool = Executors.newFixedThreadPool(4)) {
            for (int i = 0; i < 4; i++) {
                writers.add(pool.submit(() -> {
                    aggregator.addTimerMetric("db", 7, null);
                    started.countDown();
                    rotate.await(5, TimeUnit.SECONDS);
                    for (int j = 0; j < 5000; j++) {
                        aggregator.addTimerMetric("db", 7, null);
                    }
                    return null;
                }));
            }
            assertTrue(started.await(5, TimeUnit.SECONDS));
            total += verifyWindow(aggregator);
            rotate.countDown();
            for (int i = 0; i < 100; i++) {
                total += verifyWindow(aggregator);
            }
            for (Future<?> writer : writers) {
                writer.get(5, TimeUnit.SECONDS);
            }
        }
        total += verifyWindow(aggregator);
        assertEquals(20004, total);
    }

    private int verifyWindow(MetricTagAggregator aggregator) {
        var window = aggregator.getAndResetMetrics();
        int count = 0;
        for (var timer : window.getOrDefault("db", Map.of()).values()) {
            int samples = timer.getCount().get();
            assertEquals(samples * 7L, timer.getSum().get());
            count += samples;
        }
        return count;
    }
}
