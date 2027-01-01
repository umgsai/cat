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
package com.dianping.cat.report.page.cross.display;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.consumer.cross.model.entity.Local;
import com.dianping.cat.consumer.cross.model.entity.Name;
import com.dianping.cat.consumer.cross.model.entity.Remote;
import com.dianping.cat.consumer.cross.model.entity.Type;
import com.dianping.cat.consumer.cross.model.transform.BaseVisitor;
import com.dianping.cat.service.HostinfoService;

import lombok.Setter;
import lombok.experimental.Accessors;

public class MethodInfo extends BaseVisitor {

	private static final String ALL_METHODS = "AllMethods";

	private Map<String, NameDetailInfo> callProjectsInfo = new LinkedHashMap<String, NameDetailInfo>();

	private Map<String, NameDetailInfo> serviceProjectsInfo = new LinkedHashMap<String, NameDetailInfo>();

	private Map<String, NameDetailInfo> callerProjectsInfo = new LinkedHashMap<String, NameDetailInfo>();

	@Setter
	private String remoteProject;

	@Setter
	@Accessors(chain = true)
	private String clientIp;

	private String currentType;

	private String currentRole;

	@Setter
	@Accessors(chain = true)
	private String remoteIp;

	private long reportDuration;

	@Setter
	@Accessors(chain = true)
	private String query;

	@Setter
	@Accessors(chain = true)
	private String callSortBy = "Avg";

	@Setter
	@Accessors(chain = true)
	private String serviceSortBy = "Avg";

	private HostinfoService hostInfoService;

	public MethodInfo(long reportDuration) {
		this.reportDuration = reportDuration;
	}

	private void addCallerProject(String type, Name name) {
		String id = name.getId();
		NameDetailInfo all = callerProjectsInfo.get(ALL_METHODS);

		if (all == null) {
			all = new NameDetailInfo(reportDuration, ALL_METHODS, remoteIp, type);
			callerProjectsInfo.put(ALL_METHODS, all);
		}
		NameDetailInfo info = callerProjectsInfo.get(id);

		if (info == null) {
			info = new NameDetailInfo(reportDuration, name.getId(), remoteIp, type);
			callerProjectsInfo.put(id, info);
		}
		info.mergeName(name);
		all.mergeName(name);
	}

	private void addCallProject(String type, Name name) {
		String id = name.getId();
		NameDetailInfo all = callProjectsInfo.get(ALL_METHODS);

		if (all == null) {
			all = new NameDetailInfo(reportDuration, ALL_METHODS, remoteIp, type);
			callProjectsInfo.put(ALL_METHODS, all);
		}
		NameDetailInfo info = callProjectsInfo.get(id);

		if (info == null) {
			info = new NameDetailInfo(reportDuration, name.getId(), remoteIp, type);
			callProjectsInfo.put(id, info);
		}
		info.mergeName(name);
		all.mergeName(name);
	}

	private void addServiceProject(String type, Name name) {
		String id = name.getId();
		NameDetailInfo all = serviceProjectsInfo.get(ALL_METHODS);

		if (all == null) {
			all = new NameDetailInfo(reportDuration, ALL_METHODS, remoteIp, type);
			serviceProjectsInfo.put(ALL_METHODS, all);
		}
		NameDetailInfo info = serviceProjectsInfo.get(id);

		if (info == null) {
			info = new NameDetailInfo(reportDuration, name.getId(), remoteIp, type);
			serviceProjectsInfo.put(id, info);
		}
		info.mergeName(name);
		all.mergeName(name);
	}

	public Map<String, NameDetailInfo> getCallerProjectsInfo() {
		return callerProjectsInfo;
	}

	public Collection<NameDetailInfo> getCallProjectsInfo() {
		List<NameDetailInfo> values = new ArrayList<NameDetailInfo>(callProjectsInfo.values());

		Collections.sort(values, new NameComparator(callSortBy));
		return values;
	}

	public String getQuery() {
		return query;
	}

	public long getReportDuration() {
		return reportDuration;
	}

	public List<NameDetailInfo> getServiceProjectsInfo() {
		List<NameDetailInfo> values = new ArrayList<NameDetailInfo>(serviceProjectsInfo.values());

		Collections.sort(values, new NameComparator(serviceSortBy));
		return values;
	}

	private boolean isFit(String queryName, String methodName) {
		String[] args = queryName.split("\\|");

		if (args != null) {
			for (String str : args) {
				if (str.length() > 0 && methodName.toLowerCase().contains(str.trim().toLowerCase())) {
					return true;
				}
			}
		}
		return false;
	}

	private boolean projectContains(String projectName, String app, String ip, String role) {
		if (remoteIp.startsWith("All")) {
			if (remoteProject.startsWith("AllClient") && (role.endsWith("Client") || role.endsWith("Caller"))) {
				return true;
			} else if (remoteProject.startsWith("AllServer") && role.endsWith("Server")) {
				return true;
			}
			if (StringUtils.isNotEmpty(app)) {
				if (app.equalsIgnoreCase(projectName)) {
					return true;
				}
			} else {
				if (ip.indexOf(':') > 0) {
					ip = ip.substring(0, ip.indexOf(':'));
				}
				String domain = hostInfoService.queryDomainByIp(ip);
				if (projectName.equalsIgnoreCase(domain)) {
					return true;
				}
			}
			return false;
		}
		return false;
	}

	public void setHostinfoService(HostinfoService hostinfoService) {
		hostInfoService = hostinfoService;
	}

	@Override
	public void visitLocal(Local local) {
		if (clientIp.equalsIgnoreCase("All") || clientIp.equalsIgnoreCase(local.getId())) {
			super.visitLocal(local);
		}
	}

	@Override
	public void visitName(Name name) {
		String role = currentRole;

		if (StringUtils.isEmpty(query) || isFit(query, name.getId())) {
			if (role != null && role.endsWith("Client")) {
				addServiceProject(currentType, name);
			} else if (role != null && role.endsWith("Server")) {
				addCallProject(currentType, name);
			} else if (role != null && role.endsWith("Caller")) {
				addCallerProject(currentType, name);
			}
		}
	}

	@Override
	public void visitRemote(Remote remote) {
		String role = remote.getRole();
		String ip = remote.getIp();

		if (ip == null) {
			ip = remote.getId();

			if (ip.endsWith(":Caller") && role.endsWith("Caller")) {
				ip = ip.substring(0, ip.indexOf(":Caller"));
			}
		}
		String app = remote.getApp();

		if (projectContains(remoteProject, app, ip, role) || remoteIp.equals(ip)) {
			currentRole = role;
			super.visitRemote(remote);
		}
	}

	@Override
	public void visitType(Type type) {
		currentType = type.getId();
		super.visitType(type);
	}

}
