/*
 * Copyright (c) 2011-2018, Meituan Dianping. All Rights Reserved.
 *
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dianping.cat.analyzer;

import com.dianping.cat.CatConstants;
import com.dianping.cat.Cat;
import com.dianping.cat.message.Metric;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.util.StringUtils;

import java.util.Map;
import java.util.Map.Entry;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.locks.ReentrantReadWriteLock;

import com.dianping.cat.log.CatLogger;

public class MetricTagAggregator {
    private static final MetricTagAggregator instance = new MetricTagAggregator();
    public static int MAX_KEY_SIZE = 1000;
    private static final String OTHERS = "others";
    private static final String EMPTY = "empty";
    private final ReentrantReadWriteLock window = new ReentrantReadWriteLock();
    private Map<String, Map<String, MetricTagItem>> metrics = new ConcurrentHashMap<>();
    private ConcurrentHashMap<String, Integer> metricThresholds = new ConcurrentHashMap<String, Integer>();

    public static MetricTagAggregator getInstance() {
        return instance;
    }

    public void addCountMetric(String name, int quantity, Map<String, String> tags) {
        String tagKey = buildTagKey(tags);
        window.readLock().lock();
        try {
            makeSureMetricExist(name, tagKey).count.addAndGet(quantity);
        } finally {
            window.readLock().unlock();
        }
    }

    public void addTimerMetric(String name, long durationInMillis, Map<String, String> tags) {
        String tagKey = buildTagKey(tags);
        window.readLock().lock();
        try {
            MetricTagItem item = makeSureMetricExist(name, tagKey);
            item.timer = true;
            item.count.incrementAndGet();
            item.sum.addAndGet(durationInMillis);
            if (item.slowThreshold > 0 && durationInMillis > item.slowThreshold) {
                item.slowCount.incrementAndGet();
            }
        } finally {
            window.readLock().unlock();
        }
    }

    private void buildMetricMessage(Long time, Map<String, Map<String, MetricTagItem>> datas) {
        Transaction transaction = Cat.newTransaction(CatConstants.CAT_SYSTEM, this.getClass().getSimpleName());

        for (Entry<String, Map<String, MetricTagItem>> entry : datas.entrySet()) {
            String key = entry.getKey();
            Map<String, MetricTagItem> items = entry.getValue();

            for (Entry<String, MetricTagItem> tagItem : items.entrySet()) {
                String tagKey = tagItem.getKey();
                MetricTagItem item = tagItem.getValue();
                int count = item.getCount().get();
                long sum = item.getSum().get();

                if (EMPTY.equals(tagKey)) {
                    int slowCount = item.getSlowCount();

                    if (item.timer) {
                        logMetric(key, "S,C", String.format("%s,%s", count, sum), time);
                    } else if (count > 0) {
                        logMetric(key, "C", String.valueOf(count), time);
                    }

                    if (slowCount > 0) {
                        logMetric(key + ".slowCount", "C", String.valueOf(item.getSlowCount()), time);
                    }
                } else {
                    if (count > 0) {
                        if (item.timer) {
                            logMetric(key, "TD", String.format("%s,%s,%s", count, sum, tagKey), time);
                        } else {
                            logMetric(key, "TC", String.format("%s,%s,%s", count, count, tagKey), time);
                        }
                    }
                }
            }
        }

        MessageTree tree = Cat.getManager().getThreadLocalMessageTree();

        tree.setDomain(getDomain());
        tree.setDiscardPrivate(false);

        transaction.setStatus(Transaction.SUCCESS);
        transaction.complete();
    }

    private MetricTagItem createMetricItem(String key) {
        MetricTagItem item = new MetricTagItem();
        item.setKey(key);
        Integer threshold = metricThresholds.get(key);

        if (threshold != null) {
            item.setSlowThreshold(threshold);
        }
        return item;
    }

    private String buildTagKey(Map<String, String> tags) {
        if (tags == null || tags.isEmpty()) {
            return EMPTY;
        } else {
            StringBuilder sb = new StringBuilder();
            boolean first = true;

            for (Entry<String, String> tag : new TreeMap<>(tags).entrySet()) {
                if (!first) {
                    sb.append('&');
                } else {
                    first = false;
                }
                sb.append(tag.getKey()).append('=').append(tag.getValue());
            }
            return sb.toString();
        }
    }

    public void setMetricSlowThreshold(String key, int slow) {
        metricThresholds.put(key, slow);
    }

    Map<String, Map<String, MetricTagItem>> getAndResetMetrics() {
        // Finish in-flight updates before detaching the window. Encode and send outside the lock.
        window.writeLock().lock();
        try {
            Map<String, Map<String, MetricTagItem>> previous = metrics;
            metrics = new ConcurrentHashMap<>();
            return previous;
        } finally {
            window.writeLock().unlock();
        }
    }

    protected String getDomain() {
        return Cat.getManager().getDomain();
    }

    private void logMetric(String name, String status, String keyValuePairs, Long time) {
        try {
            Metric metric = Cat.getProducer().newMetric("", name);

            if (StringUtils.isNotEmpty(keyValuePairs)) {
                metric.addData(keyValuePairs);
            }

            if (time != null) {
                metric.setTimestamp(time);
            }

            metric.setStatus(status);
            metric.complete();
        } catch (Exception e) {
            CatLogger.getInstance().warn("MetricTagAggregator.logMetric failed.", e);
        }
    }

    private MetricTagItem makeSureMetricExist(String key, String tagKey) {
        Map<String, MetricTagItem> items = metrics.computeIfAbsent(key, ignored -> new ConcurrentHashMap<>());
        MetricTagItem item = items.get(tagKey);
        if (item != null) {
            return item;
        }
        if (items.size() >= MAX_KEY_SIZE) {
            Cat.logEvent("cat.TooManyTagValuesForMetric", key);
            tagKey = OTHERS;
        }
        return items.computeIfAbsent(tagKey, ignored -> createMetricItem(key));
    }

    void sendMetricTagData() {
        Map<String, Map<String, MetricTagItem>> items = getAndResetMetrics();
        sendMetricMessage(null, items);
    }

    private void sendMetricMessage(Long time, Map<String, Map<String, MetricTagItem>> items) {
        boolean hasData = false;

        for (Map<String, MetricTagItem> entry : items.values()) {
            for (Entry<String, MetricTagItem> item : entry.entrySet()) {
                if (item.getValue().getCount().get() > 0) {
                    hasData = true;
                    break;
                }
            }
        }

        if (hasData) {
            buildMetricMessage(time, items);
        }
    }

    public class MetricTagItem {

        private String key;

        private int slowThreshold;
        private volatile boolean timer;

        private AtomicInteger count = new AtomicInteger();

        private AtomicInteger slowCount = new AtomicInteger();

        private AtomicLong sum = new AtomicLong();

        AtomicInteger getCount() {
            return count;
        }

        String getKey() {
            return key;
        }

        AtomicLong getSum() {
            return sum;
        }

        int getSlowCount() {
            return slowCount.get();
        }

        int getSlowThreshold() {
            return slowThreshold;
        }

        void setCount(AtomicInteger count) {
            this.count = count;
        }

        void setKey(String key) {
            this.key = key;
        }

        void setSlowThreshold(int slowThreshold) {
            this.slowThreshold = slowThreshold;
        }

    }

}
