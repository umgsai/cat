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
package com.dianping.cat;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;

public class Api {

	private static final String BU_API = "http://api.cmdb.dp/api/v0.1/bu";

	private static final String PROJECT_API = "http://api.cmdb.dp/api/v0.1/bu/%s/products?page=%s";

	public static void main(String args[]) throws Exception {
		String content = fetchContent(BU_API);

		JSONObject object = JSONObject.parseObject(content);
		JSONArray projectArray = object.getJSONArray("bu");
		int length = projectArray.size();

		for (int i = 0; i < length; i++) {
			JSONObject project = projectArray.getJSONObject(i);
			String bu = project.getString("bu_name");

			String nextUrl = String.format(PROJECT_API, bu, String.valueOf(1));
			String detailContent = fetchContent(nextUrl);
			print(bu, detailContent);

			findNextProjects(bu, detailContent);

			System.out.println();
		}
	}

	private static void findNextProjects(String bu, String detailContent) throws Exception, IOException {
		JSONObject jobject = JSONObject.parseObject(detailContent);
		int number = jobject.getIntValue("numfound");
		int index = (int) Math.ceil(number * 1.0 / 25.0);

		for (int j = 2; j <= index; j++) {
			String nextUrl = String.format(PROJECT_API, bu, String.valueOf(j));
			String content = fetchContent(nextUrl);

			print(bu, content);
		}
	}

	private static void print(String bu, String detailContent) throws Exception {
		JSONObject object = JSONObject.parseObject(detailContent);
		JSONArray projectArray = object.getJSONArray("products");
		int length = projectArray.size();

		for (int i = 0; i < length; i++) {
			JSONObject project = projectArray.getJSONObject(i);
			String projectName = project.getString("product_name");

			System.out.println(bu + "\t" + projectName);
		}
	}

	private static String fetchContent(String url) throws IOException {
		URLConnection connection = new URL(url).openConnection();

		connection.setReadTimeout(1000);
		connection.setConnectTimeout(1000);
		try (InputStream in = connection.getInputStream()) {
			return new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
		}
	}

}
