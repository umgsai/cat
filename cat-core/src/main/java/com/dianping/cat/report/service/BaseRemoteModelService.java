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
package com.dianping.cat.report.service;

import com.dianping.cat.Cat;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.message.Message;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.report.server.RemoteServersManager;
import org.apache.commons.collections.CollectionUtils;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLConnection;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map.Entry;
import java.util.Set;
import java.util.zip.GZIPInputStream;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public abstract class BaseRemoteModelService<T> extends ModelServiceWithCalSupport implements ModelService<T> {
	@Setter
	private RemoteServersManager remoteServersManager;

	@Setter
	private ServerConfigManager serverConfigManager;

	@Setter
	private String host;

	private String name;

	@Setter
	private int port = 2281; // default admin port

	@Setter
	private String serviceUri = "/cat/r/model";

	public BaseRemoteModelService(String name) {
		this.name = name;
	}

	protected abstract T buildModel(String xml) throws SAXException, IOException;

	public URL buildUrl(ModelRequest request) throws MalformedURLException {
		StringBuilder sb = new StringBuilder(64);

		for (Entry<String, String> e : request.getProperties().entrySet()) {
			if (e.getValue() != null) {
				try {
					sb.append('&');
					sb.append(e.getKey()).append('=').append(URLEncoder.encode(e.getValue(), "utf-8"));
				} catch (Exception ex) {
					log.warn("Failed to encode remote model request parameter, request={}, key={}, value={}.",
					      request, e.getKey(), e.getValue(), ex);
					Cat.logError(ex);
				}
			}
		}
		String url = String.format("http://%s:%s%s/%s/%s/%s?op=xml%s", host, port, serviceUri, name,
		      request.getDomain(), request.getPeriod(), sb.toString());

		return new URL(url);
	}

	@Override
	public String getName() {
		return name;
	}

	@Override
	public ModelResponse<T> invoke(ModelRequest request) {
		Transaction t = newTransaction("ModelService", getClass().getSimpleName());

		try {
			URL url = buildUrl(request);

			t.addData(url.toString());

			String xml = readUrl(url);

			int len = xml == null ? 0 : xml.length();

			t.addData("length", len);

			if (len > 0) {
				ModelResponse<T> response = new ModelResponse<T>();
				T report = buildModel(xml);

				response.setModel(report);
				t.setStatus(Message.SUCCESS);

				return response;
			} else {
				t.setStatus("NoReport");
			}
		} catch (Exception e) {
			log.warn("buildUrl failed in BaseRemoteModelService.invoke.", e);
			t.setStatus(e);
		} finally {
			t.complete();
		}

		return null;
	}

	@Override
	public boolean isEligible(ModelRequest request) {
		ModelPeriod period = request.getPeriod();

		if (serverConfigManager.isRemoteServersFixed() && isServersFixed()) {
			Set<String> servers = remoteServersManager.queryServers(request.getDomain(), request.getStartTime());
			boolean validate = CollectionUtils.isEmpty(servers) || servers.contains(host);

			if (validate) {
				return !period.isHistorical();
			} else {
				return false;
			}
		} else {
			return !period.isHistorical();
		}
	}

	public abstract boolean isServersFixed();

	private String readUrl(URL url) throws IOException {
		URLConnection connection = url.openConnection();

		connection.setConnectTimeout(1000);
		connection.setReadTimeout(10000);
		connection.setRequestProperty("Accept-Encoding", "gzip");

		try (InputStream raw = connection.getInputStream();
		      InputStream in = "gzip".equalsIgnoreCase(connection.getContentEncoding()) ? new GZIPInputStream(raw) : raw) {
			return new String(in.readAllBytes(), StandardCharsets.UTF_8);
		}
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder(64);

		sb.append(getClass().getSimpleName()).append('[');
		sb.append("name=").append(name);
		sb.append(']');

		return sb.toString();
	}
}
