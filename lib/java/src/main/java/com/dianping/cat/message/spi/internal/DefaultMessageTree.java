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
package com.dianping.cat.message.spi.internal;

import com.dianping.cat.Cat;
import com.dianping.cat.message.*;
import com.dianping.cat.message.internal.MessageId;
import com.dianping.cat.message.io.BufReleaseHelper;
import com.dianping.cat.message.spi.MessageTree;
import com.dianping.cat.message.spi.codec.PlainTextMessageCodec;
import io.netty.buffer.ByteBuf;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.log.CatLogger;

import lombok.Getter;
import lombok.Setter;

public class DefaultMessageTree implements MessageTree {
    private ByteBuf buf;
    @Getter
    @Setter
    private String domain;
    @Getter
    @Setter
    private String hostName;
    @Getter
    @Setter
    private String ipAddress;
    @Getter
    @Setter
    private Message message;
    @Getter
    @Setter
    private String messageId;
    @Getter
    @Setter
    private String parentMessageId;
    @Getter
    @Setter
    private String rootMessageId;
    @Getter
    @Setter
    private String sessionToken;
    @Getter
    @Setter
    private String threadGroupName;
    @Getter
    @Setter
    private String threadId;
    @Getter
    @Setter
    private String threadName;
    @Setter
    private MessageId formatMessageId;
    private boolean discard = true;
    @Getter
    @Setter
    private boolean hitSample = false;

    @Getter
    private List<Transaction> transactions;
    @Getter
    private List<Event> events;
    @Getter
    private List<Heartbeat> heartbeats;
    @Getter
    private List<Metric> metrics;
    @Getter
    private List<ForkableTransaction> forkableTransactions;

    @Override
    public synchronized void addForkableTransaction(ForkableTransaction forkableTransaction) {
        if (forkableTransactions == null) {
            forkableTransactions = new ArrayList<ForkableTransaction>();
        }

        forkableTransactions.add(forkableTransaction);
    }

    public void addHeartbeat(Heartbeat heartbeat) {
        if (heartbeats == null) {
            heartbeats = new ArrayList<Heartbeat>();
        }

        heartbeats.add(heartbeat);
    }

    @Override
    public boolean canDiscard() {
        return discard;
    }

    public void clearMessageList() {
        if (transactions != null) {
            transactions.clear();
        }

        if (events != null) {
            events.clear();
        }

        if (heartbeats != null) {
            heartbeats.clear();
        }

        if (metrics != null) {
            metrics.clear();
        }
    }

    @Override
    protected Object clone() throws CloneNotSupportedException {
        return super.clone();
    }

    @Override
    public MessageTree copy() {
        MessageTree tree = new DefaultMessageTree();

        tree.setDomain(domain);
        tree.setHostName(hostName);
        tree.setIpAddress(ipAddress);
        tree.setMessageId(messageId);
        tree.setParentMessageId(parentMessageId);
        tree.setRootMessageId(rootMessageId);
        tree.setSessionToken(sessionToken);
        tree.setThreadGroupName(threadGroupName);
        tree.setThreadId(threadId);
        tree.setThreadName(threadName);
        tree.setMessage(message);
        tree.setDiscardPrivate(discard);
        tree.setHitSample(hitSample);
        return tree;
    }

    public MessageTree copyForTest() {
        ByteBuf buf = null;
        try {
            PlainTextMessageCodec codec = new PlainTextMessageCodec();
            buf = codec.encode(this);

            return codec.decode(buf);
        } catch (Exception ex) {
            CatLogger.getInstance().warn("DefaultMessageTree.copyForTest failed.", ex);
            Cat.logError(ex);
            return null;
        } finally {
            BufReleaseHelper.release(buf);
        }
    }

    public List<Event> findOrCreateEvents() {
        if (events == null) {
            events = new ArrayList<Event>();
        }
        return events;
    }

    public List<Heartbeat> findOrCreateHeartbeats() {
        if (heartbeats == null) {
            heartbeats = new ArrayList<Heartbeat>();
        }
        return heartbeats;
    }

    public List<Metric> findOrCreateMetrics() {
        if (metrics == null) {
            metrics = new ArrayList<Metric>();
        }
        return metrics;
    }

    public List<Transaction> findOrCreateTransactions() {
        if (transactions == null) {
            transactions = new ArrayList<Transaction>();
        }
        return transactions;
    }

    public ByteBuf getBuffer() {
        return buf;
    }

    public MessageId getFormatMessageId() {
        if (formatMessageId == null) {
            formatMessageId = MessageId.parse(messageId);
        }

        return formatMessageId;
    }

    public void setBuffer(ByteBuf buf) {
        this.buf = buf;
    }

    public void setDiscardPrivate(boolean discard) {
        this.discard = discard;
    }

    @Override
    public String toString() {
        return PlainTextMessageCodec.encodeTree(this);
    }

}
