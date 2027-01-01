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

import lombok.Getter;
import lombok.Setter;

public class DefaultMessageTree implements MessageTree {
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
	public String getMessageId() {
		if (messageId == null) {
			messageId = factory.getNextId();
		}

		return messageId;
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
