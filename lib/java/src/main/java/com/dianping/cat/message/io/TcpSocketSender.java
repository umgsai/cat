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
package com.dianping.cat.message.io;

import com.dianping.cat.analyzer.LocalAggregator;
import com.dianping.cat.configuration.DefaultClientConfigService;
import com.dianping.cat.configuration.MessageType;
import com.dianping.cat.log.CatLogger;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.internal.DefaultTransaction;
import com.dianping.cat.message.internal.MessageIdFactory;
import com.dianping.cat.message.queue.DefaultMessageQueue;
import com.dianping.cat.message.queue.PriorityMessageQueue;
import com.dianping.cat.message.spi.MessageCodec;
import com.dianping.cat.message.spi.MessageQueue;
import com.dianping.cat.message.spi.MessageStatistics;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.spi.codec.NativeMessageCodec;
import com.dianping.cat.message.spi.codec.PlainTextMessageCodec;
import com.dianping.cat.message.spi.internal.DefaultMessageStatistics;
import com.dianping.cat.status.AbstractCollector;
import com.dianping.cat.status.StatusExtensionRegister;
import com.dianping.cat.util.Threads;
import io.netty.buffer.ByteBuf;
import io.netty.channel.Channel;
import io.netty.channel.ChannelFuture;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;

public class TcpSocketSender implements Threads.Task, MessageSender {
    private final MessageCodec nativeCodec = new NativeMessageCodec();
    private final MessageStatistics statistics = new DefaultMessageStatistics();
    private final DefaultClientConfigService configService = DefaultClientConfigService.getInstance();
    private volatile PendingMessages pending = new PendingMessages();
    private final MessageIdFactory factory = MessageIdFactory.getInstance();
    private final ChannelManager channelManager = ChannelManager.getInstance();

    private volatile boolean active = true;
    private static final int SIZE = 5000;
    private static final long HOUR = 1000 * 60 * 60L;
    private static final CatLogger LOGGER = CatLogger.getInstance();
    private static final TcpSocketSender INSTANCE = new TcpSocketSender();

    public static TcpSocketSender getInstance() {
        return INSTANCE;
    }

    @Override
    public String getName() {
        return "netty-tcp-data-sender";
    }

    private TcpSocketSender() {
        configService.onMessageBlock(this::discardPendingMessages);
        Threads.forGroup("cat").start(channelManager);

        StatusExtensionRegister.getInstance().register(new AbstractCollector() {

            @Override
            public String getId() {
                return "cat.status";
            }

            @Override
            public Map<String, String> getProperties() {
                Map<String, String> map = new LinkedHashMap<String, String>();

                map.put("cat.status.send.sample.ratio", String.valueOf(configService.getSamplingRate() * 100));
                PendingMessages current = pending;
                map.put("cat.status.send.queue.size", String.valueOf(current.messages.size()));
                map.put("cat.status.send.atomic.queue.size", String.valueOf(current.atomic.getQueueSize()));

                Map<String, Long> values = statistics.getStatistics();

                for (Entry<String, Long> entry : values.entrySet()) {
                    map.put(entry.getKey(), String.valueOf(entry.getValue()));
                }

                return map;
            }
        });
    }

    private final class PendingMessages {
        final MessageQueue messages = new PriorityMessageQueue(SIZE);
        final AtomicMessageManager atomic = new AtomicMessageManager(SIZE, this);
    }

    private synchronized void discardPendingMessages() {
        // Producers and the encoder can finish on the old queues without replaying them after unblock.
        pending = new PendingMessages();
    }

    private void logMessageDiscard(MessageTree tree) {
        statistics.onOverflowed(tree);
    }

    private void offer(PendingMessages current, MessageTree tree) {
        MessageType type = configService.parseMessageType(tree);
        boolean result = true;

        switch (type) {
            case NORMAL_MESSAGE:
                result = current.messages.offer(tree);
                break;
            case SMALL_TRANSACTION:
                result = current.atomic.offerToQueue(tree);
                break;
            case STAND_ALONE_EVENT:
                processTreeInClient(tree);
                break;
        }

        if (!result) {
            processTreeInClient(tree);

            if (!tree.canDiscard()) {
                logMessageDiscard(tree);
            }
        }
    }

    private void processMessage(PendingMessages queues) {
        MessageQueue messageQueue = queues.messages;
        ChannelFuture channel = channelManager.channel();

        if (channel != null) {
            MessageTree tree = null;

            try {
                tree = messageQueue.poll();

                if (tree != null) {
                    sendInternal(queues, channel, tree);
                    tree.setMessage(null);
                }
            } catch (Throwable t) {
                LOGGER.error(PlainTextMessageCodec.encodeTree(tree));
                LOGGER.error("Error when sending message over TCP socket!", t);
            }
        } else {
            long current = System.currentTimeMillis();
            long oldTimestamp = current - HOUR;

            while (true) {
                try {
                    MessageTree tree = messageQueue.peek();

                    if (tree != null && tree.getMessage().getTimestamp() < oldTimestamp) {
                        MessageTree discardTree = messageQueue.poll();

                        if (discardTree != null) {
                            statistics.onOverflowed(discardTree);
                        }
                    } else {
                        break;
                    }
                } catch (Exception e) {
                    LOGGER.error("Unable to discard expired CAT message trees.", e);
                    break;
                }
            }

            try {
                Thread.sleep(5);
            } catch (Exception e) {
                LOGGER.warn("TcpSocketSender.processMessage failed.", e);
                active = false;
            }
        }
    }

    private void processTreeInClient(MessageTree tree) {
        LocalAggregator.aggregate(tree);
    }

    @Override
    public void run() {
        try {
            while (active) {
                PendingMessages current = pending;
                processMessage(current);
                current.atomic.processAtomicMessage();
            }
            Thread.interrupted(); // Clear the shutdown wakeup before polling the remaining messages.
            PendingMessages current = pending;
            current.atomic.drain();
            MessageQueue messageQueue = current.messages;
            // Drain a finite snapshot. Requeueing offline messages here prevents shutdown.
            for (int remaining = messageQueue.size(); remaining > 0; remaining--) {
                MessageTree tree = messageQueue.poll();
                if (tree == null) {
                    break;
                }
                ChannelFuture channel = channelManager.channel();
                if (channel == null) {
                    logMessageDiscard(tree);
                } else {
                    sendInternal(current, channel, tree);
                }
            }
        } finally {
            channelManager.shutdown();
        }
    }

    @Override
    public void send(MessageTree tree) {
        PendingMessages current = pending;
        if (active && !configService.isMessageBlock()) {
            double sampleRatio = configService.getSamplingRate();

            if (tree.canDiscard() && sampleRatio < 1.0 && (!tree.isHitSample())) {
                processTreeInClient(tree);
            } else {
                offer(current, tree);
            }
        }
    }

    private void sendInternal(PendingMessages current, ChannelFuture channel, MessageTree tree) {
        if (tree.getMessageId() == null) {
            tree.setMessageId(factory.getNextId());
        }

        ByteBuf buf = nativeCodec.encode(tree);
        int size = buf.readableBytes();

        synchronized (this) {
            if (current != pending || configService.isMessageBlock()) {
                buf.release();
                return;
            }
            writeFrame(channel.channel(), buf);
        }

        statistics.onBytes(size);
    }

    static void writeFrame(Channel channel, ByteBuf buf) {
        try {
            channel.writeAndFlush(buf);
        } catch (RuntimeException | Error failure) {
            LOGGER.warn("TcpSocketSender.writeFrame failed.", failure);
            // A synchronous rejection can happen before Netty takes ownership.
            if (buf.refCnt() > 0) {
                buf.release();
            }
            throw failure;
        }
    }

    @Override
    public void shutdown() {
        active = false;
    }

    public class AtomicMessageManager {
        private final MessageQueue smallMessages;
        private final PendingMessages target;
        private static final int MAX_CHILD_NUMBER = 200;
        private static final int MAX_DURATION = 1000 * 30;

        public AtomicMessageManager(int size) {
            this(size, pending);
        }

        private AtomicMessageManager(int size, PendingMessages target) {
            this.target = target;
            smallMessages = new DefaultMessageQueue(size);
        }

        public int getQueueSize() {
            return smallMessages.size();
        }

        private boolean isSameHour(long time1, long time2) {
            int hour1 = (int) (time1 / HOUR);
            int hour2 = (int) (time2 / HOUR);

            return hour1 == hour2;
        }

        private MessageTree mergeTree(MessageQueue queue) {
            int max = MAX_CHILD_NUMBER;
            DefaultTransaction t = new DefaultTransaction("System", "AtomicAggregator");
            MessageTree first = queue.poll();
            final Message message = first.getMessage();
            final long timestamp = message.getTimestamp();

            t.setStatus(Transaction.SUCCESS);
            t.setCompleted(true);
            t.setDurationStart(timestamp);
            t.setTimestamp(timestamp);
            t.setDurationInMicros(0);
            t.addChild(message);

            while (max >= 0) {
                MessageTree tree = queue.peek();

                if (tree != null) {
                    long nextTimestamp = tree.getMessage().getTimestamp();

                    if (isSameHour(timestamp, nextTimestamp)) {
                        tree = queue.poll();

                        if (tree == null) {
                            break;
                        }
                        t.addChild(tree.getMessage());
                        max--;
                    } else {
                        break;
                    }
                } else {
                    break;
                }
            }
            first.setMessage(t);
            return first;
        }

        public boolean offerToQueue(MessageTree tree) {
            return smallMessages.offer(tree);
        }

        public void processAtomicMessage() {
            processNormalAtomicMessage();
        }

        void processNormalAtomicMessage() {
            while (shouldMerge(smallMessages)) {
                offer(target, mergeTree(smallMessages));
            }
        }

        private void drain() {
            while (smallMessages.peek() != null) {
                offer(target, mergeTree(smallMessages));
            }
        }

        private boolean shouldMerge(MessageQueue queue) {
            MessageTree tree = queue.peek();

            if (tree != null) {
                long firstTime = tree.getMessage().getTimestamp();
                return System.currentTimeMillis() - firstTime > MAX_DURATION || queue.size() >= MAX_CHILD_NUMBER;
            }
            return false;
        }
    }
}
