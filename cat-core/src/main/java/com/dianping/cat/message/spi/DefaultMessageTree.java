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
package com.dianping.cat.message.spi;

import java.nio.charset.Charset;
import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.Cat;
import com.dianping.cat.message.Event;
import com.dianping.cat.message.Heartbeat;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Metric;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.message.codec.PlainTextMessageCodec;
import com.dianping.cat.message.tree.MessageId;

import io.netty.buffer.ByteBuf;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultMessageTree implements MessageTree {
	private ByteBuf buf;

	@Setter(onMethod_ = @Override)
	private String domain;

	@Setter(onMethod_ = @Override)
	private String hostName;

	@Setter(onMethod_ = @Override)
	private String ipAddress;

	@Setter(onMethod_ = @Override)
	private Message message;

	private String messageId;

	private String parentMessageId;

	private String rootMessageId;

	@Setter(onMethod_ = @Override)
	private String sessionToken;

	@Setter(onMethod_ = @Override)
	private String threadGroupName;

	@Setter(onMethod_ = @Override)
	private String threadId;

	@Setter(onMethod_ = @Override)
	private String threadName;

	@Setter
	private MessageId formatMessageId;

	@Setter
	private boolean discard = true;

	@Setter(onMethod_ = @Override)
	private boolean processLoss = false;

	@Setter(onMethod_ = @Override)
	private boolean hitSample = false;

	private List<Event> events = new ArrayList<Event>();

	private List<Transaction> transactions = new ArrayList<Transaction>();

	private List<Heartbeat> heartbeats = new ArrayList<Heartbeat>();

	private List<Metric> metrics = new ArrayList<Metric>();

	@Override
	public boolean canDiscard() {
		return discard;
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

	public MessageTree copyForTest() {
		ByteBuf buf = null;
		try {
			PlainTextMessageCodec codec = new PlainTextMessageCodec();
			buf = codec.encode(this);
			buf.readInt(); // get rid of length

			return codec.decode(buf);
		} catch (Exception ex) {
			log.warn("Unable to copy message tree for test, domain={}, messageId={}.", domain, messageId, ex);
			Cat.logError(ex);
		} finally {
			BufReleaseHelper.release(buf);
		}

		return null;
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

	public ByteBuf getBuffer() {
		return buf;
	}

	public void setBuffer(ByteBuf buf) {
		this.buf = buf;
	}

	@Override
	public String getDomain() {
		return domain;
	}

	public List<Event> getEvents() {
		return events;
	}

	public MessageId getFormatMessageId() {
		if (formatMessageId == null) {
			formatMessageId = MessageId.parse(messageId);
		}

		return formatMessageId;
	}

	public List<Heartbeat> getHeartbeats() {
		return heartbeats;
	}

	@Override
	public String getHostName() {
		return hostName;
	}

	@Override
	public String getIpAddress() {
		return ipAddress;
	}

	@Override
	public String getSessionToken() {
		return sessionToken;
	}

	@Override
	public Message getMessage() {
		return message;
	}

	@Override
	public String getMessageId() {
		return messageId;
	}

	@Override
	public void setMessageId(String messageId) {
		if (StringUtils.isNotEmpty(messageId)) {
			this.messageId = messageId;
		}
	}

	public List<Metric> getMetrics() {
		return metrics;
	}

	@Override
	public String getParentMessageId() {
		return parentMessageId;
	}

	@Override
	public void setParentMessageId(String parentMessageId) {
		if (StringUtils.isNotEmpty(parentMessageId)) {
			this.parentMessageId = parentMessageId;
		}
	}

	@Override
	public String getRootMessageId() {
		return rootMessageId;
	}

	@Override
	public void setRootMessageId(String rootMessageId) {
		if (StringUtils.isNotEmpty(rootMessageId)) {
			this.rootMessageId = rootMessageId;
		}
	}

	@Override
	public String getThreadGroupName() {
		return threadGroupName;
	}

	@Override
	public String getThreadId() {
		return threadId;
	}

	@Override
	public String getThreadName() {
		return threadName;
	}

	public List<Transaction> getTransactions() {
		return transactions;
	}

	@Override
	public boolean isProcessLoss() {
		return processLoss;
	}

	@Override
	public boolean isHitSample() {
		return hitSample;
	}

	public void setDiscardPrivate(boolean discard) {
		this.discard = discard;
	}

	@Override
	public String toString() {
		ByteBuf buf = null;
		String result = "";
		try {
			PlainTextMessageCodec codec = new PlainTextMessageCodec();
			buf = codec.encode(this);
			buf.readInt(); // get rid of length
			result = buf.toString(Charset.forName("utf-8"));
		} catch (Exception ex) {
			log.warn("Unable to serialize message tree, domain={}, messageId={}.", domain, messageId, ex);
			Cat.logError(ex);
		} finally {
			if (buf != null) {
				BufReleaseHelper.release(buf);
			}
		}

        return result;
    }


}
