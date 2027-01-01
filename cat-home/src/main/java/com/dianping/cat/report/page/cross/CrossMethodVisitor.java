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
package com.dianping.cat.report.page.cross;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.Constants;
import com.dianping.cat.consumer.cross.model.entity.Local;
import com.dianping.cat.consumer.cross.model.entity.Name;
import com.dianping.cat.consumer.cross.model.entity.Remote;
import com.dianping.cat.consumer.cross.model.transform.BaseVisitor;
import com.dianping.cat.report.page.cross.display.MethodQueryInfo;

public class CrossMethodVisitor extends BaseVisitor {

	public static final String UNKNOWN_PROJECT = "UnknownProject";

	private String currentRole;

	private String remoteIp;

	private final String method;

	private final String clientIp;

	private String app;

	private MethodQueryInfo info = new MethodQueryInfo();

	public CrossMethodVisitor(String method) {
		this(method, Constants.ALL);
	}

	public CrossMethodVisitor(String method, String clientIp) {
		this.method = method == null ? "" : method;
		this.clientIp = clientIp;
	}

	public MethodQueryInfo getInfo() {
		return info;
	}

	@Override
	public void visitLocal(Local local) {
		if (Constants.ALL.equals(clientIp) || clientIp.equals(local.getId())) {
			super.visitLocal(local);
		}
	}

	@Override
	public void visitName(Name name) {
		String methodName = name.getId();
		String ip = remoteIp;
		String domain = app;

		if (ip.indexOf(":") > -1) {
			ip = ip.substring(0, ip.indexOf(":"));
		}
		if (StringUtils.isEmpty(domain)) {
			domain = UNKNOWN_PROJECT;
		}

		if (methodName.indexOf(method) > -1) {
			info.add(ip, currentRole, domain, methodName, name);
		}
	}

	@Override
	public void visitRemote(Remote remote) {
		remoteIp = remote.getId();
		currentRole = remote.getRole();
		app = remote.getApp();
		super.visitRemote(remote);
	}

}
