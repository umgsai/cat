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
package com.dianping.cat.message.internal;

import java.nio.charset.Charset;

import com.dianping.cat.message.Message;
import com.dianping.cat.message.MessageTree;
import com.dianping.cat.message.context.MessageIdFactory;
import com.dianping.cat.message.encoder.PlainTextMessageTreeEncoder;

import io.netty.buffer.ByteBuf;
import io.netty.buffer.PooledByteBufAllocator;

import lombok.Setter;

public class DefaultMessageTree implements MessageTree {
	@Setter(onMethod_ = @Override)
	private String domain;

	@Setter(onMethod_ = @Override)
	private String hostName;

	@Setter(onMethod_ = @Override)
	private String ipAddress;

	@Setter(onMethod_ = @Override)
	private Message message;

	@Setter(onMethod_ = @Override)
	private String messageId;

	@Setter(onMethod_ = @Override)
	private String parentMessageId;

	@Setter(onMethod_ = @Override)
	private String rootMessageId;

	@Setter(onMethod_ = @Override)
	private String sessionToken;

	@Setter(onMethod_ = @Override)
	private String threadGroupName;

	@Setter(onMethod_ = @Override)
	private String threadId;

	@Setter(onMethod_ = @Override)
	private String threadName;

	private MessageIdFactory factory;

	public DefaultMessageTree(MessageIdFactory factory) {
		this.factory = factory;
	}

	public DefaultMessageTree copy() {
		DefaultMessageTree tree = new DefaultMessageTree(factory);

		tree.setDomain(domain);
		tree.setSessionToken(sessionToken);
		tree.setHostName(hostName);
		tree.setIpAddress(ipAddress);
		tree.setMessageId(messageId);
		tree.setParentMessageId(parentMessageId);
		tree.setRootMessageId(rootMessageId);
		tree.setThreadGroupName(threadGroupName);
		tree.setThreadId(threadId);
		tree.setThreadName(threadName);
		tree.setMessage(message);

		return tree;
	}

	@Override
	public String getDomain() {
		return domain;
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
	public Message getMessage() {
		return message;
	}

	@Override
	public String getMessageId() {
		if (messageId == null) {
			messageId = factory.getNextId();
		}

		return messageId;
	}

	@Override
	public String getParentMessageId() {
		return parentMessageId;
	}

	@Override
	public String getRootMessageId() {
		return rootMessageId;
	}

	@Override
	public String getSessionToken() {
		return sessionToken;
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

	public void reset() {
		message = null;
		messageId = null;
		parentMessageId = null;
		rootMessageId = null;
		sessionToken = null;
	}

	@Override
	public String toString() {
		ByteBuf buf = PooledByteBufAllocator.DEFAULT.buffer(10 * 1024); // 10K

		new PlainTextMessageTreeEncoder().encode(this, buf);

		return buf.toString(Charset.forName("utf-8"));
	}

}
