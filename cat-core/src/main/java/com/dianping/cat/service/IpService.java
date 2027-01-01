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
package com.dianping.cat.service;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.Cat;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class IpService {
	private static final String OTHER = "其他";

	private int[] areaIds;

	private Map<Integer, Area> areas;

	private int[] corpIds;

	private Map<Integer, Corporation> corps;

	private long[] ends;

	private long[] starts;

	private int[] foreignAreaIds;

	private Map<Integer, Area> foreignAreas;

	private long[] foreignEnds;

	private long[] foreignStarts;

	private volatile boolean initialized;

	private static final String FOREIGN_OTHER = "国外其他";

	private static final String FOREIGN = "国外";

	private IpInfo buildDefaultIpInfo(String nation, String other) {
		IpInfo ipInfo = new IpInfo();

		ipInfo.setNation(nation);
		ipInfo.setProvince(other);
		ipInfo.setCity(other);
		ipInfo.setChannel(other);
		return ipInfo;
	}

	private IpInfo findChinaIp(long ip) {
		int low = 0, high = starts.length - 1, mid;

		while (low <= high) {
			mid = (low + high) / 2;
			if (ip >= starts[mid] && ip <= ends[mid]) {
				IpInfo ipInfo = new IpInfo();

				Area area = areas.get(areaIds[mid]);

				if (area != null) {
					ipInfo.setNation(area.getNation());
					ipInfo.setProvince(area.getProvince());
					ipInfo.setCity(area.getCity());
				} else {
					ipInfo.setNation(OTHER);
					ipInfo.setProvince(OTHER);
					ipInfo.setCity(OTHER);
				}

				Corporation corp = corps.get(corpIds[mid]);

				if (corp != null) {
					ipInfo.setChannel(corp.getName());
				} else {
					ipInfo.setChannel(OTHER);
				}
				return ipInfo;
			} else if (ip < starts[mid]) {
				high = mid - 1;
			} else {
				low = mid + 1;
			}
		}
		return null;
	}

	private IpInfo findForeignIp(long ip) {
		int low = 0, high = foreignStarts.length - 1, mid;

		while (low <= high) {
			mid = (low + high) / 2;
			if (ip >= foreignStarts[mid] && ip <= foreignEnds[mid]) {
				IpInfo ipInfo = new IpInfo();
				Area area = foreignAreas.get(foreignAreaIds[mid]);

				if (area != null) {
					ipInfo.setNation(area.getNation());
					ipInfo.setProvince(area.getProvince());
					ipInfo.setCity(area.getCity());
				} else {
					ipInfo.setNation(FOREIGN);
					ipInfo.setProvince(FOREIGN_OTHER);
					ipInfo.setCity(FOREIGN_OTHER);
				}
				ipInfo.setChannel(FOREIGN_OTHER);
				return ipInfo;
			} else if (ip < foreignStarts[mid]) {
				high = mid - 1;
			} else {
				low = mid + 1;
			}
		}
		return buildDefaultIpInfo(FOREIGN, FOREIGN_OTHER);
	}

	private IpInfo findIpInfo(long ip) {
		IpInfo ipInfo = findChinaIp(ip);

		if (ipInfo == null) {
			ipInfo = findForeignIp(ip);
		}
		return ipInfo;
	}

	public IpInfo findIpInfoByString(String ip) {
		ensureInitialized();

		try {
			String[] segments = ip.split("\\.");
			if (segments.length != 4) {
				return null;
			}

			long ip_num = Long.parseLong(segments[0]) << 24;
			ip_num += Integer.parseInt(segments[1]) << 16;
			ip_num += Integer.parseInt(segments[2]) << 8;
			ip_num += Integer.parseInt(segments[3]);

			return findIpInfo(ip_num);
		} catch (Exception e) {
			log.warn("Unable to parse ip string, ip={}.", ip, e);
			return null;
		}
	}

	private void ensureInitialized() {
		if (!initialized) {
			initialize();
		}
	}

	private void initAreaMap(InputStream areaFile) {
		try {
			BufferedReader areaReader = new BufferedReader(new InputStreamReader(areaFile));
			String line;
			String[] strs;
			int id;
			areas = new LinkedHashMap<Integer, Area>();

			while ((line = areaReader.readLine()) != null) {
				strs = line.split(":");
				id = Integer.parseInt(strs[1]);

				String[] areaStr = strs[0].split("\\|");
				Area area = new Area();
				area.setAreaId(id);
				area.setNation(areaStr[0]);
				area.setProvince(areaStr[1]);
				area.setCity(areaStr[2]);
				areas.put(id, area);
			}
			areaReader.close();
		} catch (Exception e) {
			log.error("Unable to initialize China area map.", e);
			Cat.logError(e);
		}
	}

	private void initCorpMap(InputStream corpFile) {
		try {
			BufferedReader corpReader = new BufferedReader(new InputStreamReader(corpFile));
			String line;
			String[] strs;
			int id;
			corps = new LinkedHashMap<Integer, Corporation>();

			while ((line = corpReader.readLine()) != null) {
				strs = line.split(":");

				Corporation corp = new Corporation();
				id = Integer.parseInt(strs[1]);
				corp.setCorporationId(id);
				corp.setName(strs[0]);
				corps.put(id, corp);
			}
			corpReader.close();
		} catch (Exception e) {
			log.error("Unable to initialize China corporation map.", e);
			Cat.logError(e);
		}
	}

	private void initForeignAreaMap(InputStream areaFile) {
		try {
			BufferedReader areaReader = new BufferedReader(new InputStreamReader(areaFile));
			String line;
			String[] strs;
			String[] ids;
			foreignAreas = new LinkedHashMap<Integer, Area>();

			while ((line = areaReader.readLine()) != null) {
				strs = line.split(":");
				ids = strs[1].split(",");
				Area area = new Area();
				area.setNation("国外");
				area.setProvince(strs[0]);
				area.setCity(strs[0]);

				for (String id : ids) {
					foreignAreas.put(Integer.valueOf(id), area);
				}
			}
			areaReader.close();
		} catch (Exception e) {
			log.error("Unable to initialize foreign area map.", e);
			Cat.logError(e);
		}
	}

	public void initForeignIpTable(InputStream ipFile) {
		BufferedReader reader = null;

		try {
			reader = new BufferedReader(new InputStreamReader(ipFile));
			int size = Integer.parseInt(reader.readLine());
			String line;
			String[] strs;

			foreignStarts = new long[size];
			foreignEnds = new long[size];
			foreignAreaIds = new int[size];
			for (int i = 0; i < size; i++) {
				line = reader.readLine();
				strs = line.split(":");
				foreignStarts[i] = Long.parseLong(strs[0]);
				foreignEnds[i] = Long.parseLong(strs[1]);
				foreignAreaIds[i] = Integer.parseInt(strs[2]);
			}

		} catch (IOException e) {
			log.error("Unable to initialize foreign ip table.", e);
			Cat.logError(e);
		} finally {
			try {
				if (reader != null) {
					reader.close();
				}
			} catch (Exception e) {
				log.warn("Unable to close foreign ip table reader.", e);
				Cat.logError(e);
			}
		}
	}

	public synchronized void initialize() {
		if (initialized) {
			return;
		}

		InputStream areaFile = IpService.class.getClassLoader().getResourceAsStream("ip/area_china");
		InputStream corpFile = IpService.class.getClassLoader().getResourceAsStream("ip/corp_china");
		InputStream ipFile = IpService.class.getClassLoader().getResourceAsStream("ip/iptable_china");

		initAreaMap(areaFile);
		initCorpMap(corpFile);
		initIpTable(ipFile);

		InputStream foreignAreaFile = IpService.class.getClassLoader().getResourceAsStream("ip/area_foreign");
		InputStream foreignIpFile = IpService.class.getClassLoader().getResourceAsStream("ip/iptable_foreign");

		initForeignAreaMap(foreignAreaFile);
		initForeignIpTable(foreignIpFile);
		initialized = true;
		log.info("IpService initialized.");
	}

	public void initIpTable(InputStream ipFile) {
		BufferedReader reader = null;

		try {
			reader = new BufferedReader(new InputStreamReader(ipFile));
			int size = Integer.parseInt(reader.readLine());
			String line;
			String[] strs;

			starts = new long[size];
			ends = new long[size];
			areaIds = new int[size];
			corpIds = new int[size];
			for (int i = 0; i < size; i++) {
				line = reader.readLine();
				strs = line.split(":");
				starts[i] = Long.parseLong(strs[0]);
				ends[i] = Long.parseLong(strs[1]);
				areaIds[i] = Integer.parseInt(strs[2]);
				corpIds[i] = Integer.parseInt(strs[3]);
			}

		} catch (IOException e) {
			log.error("Unable to initialize China ip table.", e);
			Cat.logError(e);
		} finally {
			try {
				if (reader != null) {
					reader.close();
				}
			} catch (Exception e) {
				log.warn("Unable to close China ip table reader.", e);
				Cat.logError(e);
			}
		}
	}

	public static class Area {
		@Setter
		private Integer areaId;

		@Setter
		private String city;

		@Setter
		private String nation;

		@Setter
		private String province;

		public Integer getAreaId() {
			return areaId;
		}

		public String getCity() {
			return city;
		}

		public String getNation() {
			return nation;
		}

		public String getProvince() {
			return province;
		}

	}

	public static class Corporation {
		@Setter
		private Integer corporationId;

		@Setter
		private String name;

		public Integer getCorporationId() {
			return corporationId;
		}

		public String getName() {
			return name;
		}

	}

	public static class IpInfo {
		@Setter
		private String channel;

		@Setter
		private String city;

		@Setter
		private String nation;

		@Setter
		private String province;

		@Setter
		private String longitude;

		@Setter
		private String latitude;

		public String getChannel() {
			return channel;
		}

		public String getCity() {
			return city;
		}

		public String getNation() {
			return nation;
		}

		public String getProvince() {
			return province;
		}

		public String getLongitude() {
			return longitude;
		}

		public String getLatitude() {
			return latitude;
		}

	}

}
