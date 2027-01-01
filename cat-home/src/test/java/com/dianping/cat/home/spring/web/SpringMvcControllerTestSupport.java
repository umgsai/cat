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
package com.dianping.cat.home.spring.web;

import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.Map;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
final class SpringMvcControllerTestSupport {

	private SpringMvcControllerTestSupport() {
	}

	static class ResponseState {
		int status = HttpServletResponse.SC_OK;

		String redirect;

		int redirectCount;

		StringWriter body = new StringWriter();

		PrintWriter writer = new PrintWriter(body);

		String encoding;

		String contentType;
	}

	static class Dispatcher implements RequestDispatcher {
		String target;

		int forwardCount;

		ServletResponse lastResponse;

		@Override
		public void forward(ServletRequest request, ServletResponse response) throws ServletException, IOException {
			forwardCount++;
			lastResponse = response;
		}

		@Override
		public void include(ServletRequest request, ServletResponse response) throws ServletException, IOException {
			// not used by controller tests
		}
	}

	static HttpServletRequest request(final Map<String, String> parameters, final Map<String, Object> attributes,
			final String uri, final Dispatcher dispatcher) {
		return request("/cat", uri, parameters, attributes, dispatcher);
	}

	static HttpServletRequest request(final String contextPath, final String uri,
			final Map<String, String> parameters, final Map<String, Object> attributes, final Dispatcher dispatcher) {
		String path = uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;
		int split = path.indexOf('/', 1);
		return (HttpServletRequest) Proxy.newProxyInstance(SpringMvcControllerTestSupport.class.getClassLoader(),
				new Class<?>[] { HttpServletRequest.class }, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						String name = method.getName();

						if ("getContextPath".equals(name)) {
							return contextPath;
						}
						if ("getRequestURI".equals(name)) {
							return uri;
						}
						if ("getServletPath".equals(name)) {
							return split < 0 ? path : path.substring(0, split);
						}
						if ("getPathInfo".equals(name)) {
							return split < 0 ? null : path.substring(split);
						}
						if ("getParameter".equals(name)) {
							return parameters.get(args[0]);
						}
						if ("setAttribute".equals(name)) {
							attributes.put((String) args[0], args[1]);
							return null;
						}
						if ("getAttribute".equals(name)) {
							return attributes.get(args[0]);
						}
						if ("getRequestDispatcher".equals(name)) {
							dispatcher.target = (String) args[0];
							return dispatcher;
						}
						if ("toString".equals(name)) {
							return "ControllerTestRequest";
						}
						return null;
					}
				});
	}

	static HttpServletResponse response(final ResponseState state) {
		return (HttpServletResponse) Proxy.newProxyInstance(SpringMvcControllerTestSupport.class.getClassLoader(),
				new Class<?>[] { HttpServletResponse.class }, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						String name = method.getName();

						if ("setStatus".equals(name)) {
							state.status = (int) args[0];
							return null;
						}
						if ("sendRedirect".equals(name)) {
							state.redirect = (String) args[0];
							state.redirectCount++;
							return null;
						}
						if ("setCharacterEncoding".equals(name)) {
							state.encoding = (String) args[0];
							return null;
						}
						if ("setContentType".equals(name)) {
							state.contentType = (String) args[0];
							return null;
						}
						if ("getWriter".equals(name)) {
							return state.writer;
						}
						if ("getCharacterEncoding".equals(name)) {
							return state.encoding;
						}
						if ("getContentType".equals(name)) {
							return state.contentType;
						}
						if ("toString".equals(name)) {
							return "ControllerTestResponse";
						}
						return null;
					}
				});
	}

	static void inject(Object target, String fieldName, Object value) {
		Class<?> type = target.getClass();

		while (type != null) {
			try {
				Field field = type.getDeclaredField(fieldName);

				field.setAccessible(true);
				field.set(target, value);
				return;
			} catch (NoSuchFieldException e) {
				log.warn("SpringMvcControllerTestSupport.inject failed.", e);
				type = type.getSuperclass();
			} catch (Exception e) {
				log.warn("SpringMvcControllerTestSupport.inject failed.", e);
				throw new AssertionError("Unable to inject field " + fieldName, e);
			}
		}
		throw new AssertionError("Field not found: " + fieldName);
	}

	static Map<String, String> params(String... keyValues) {
		Map<String, String> parameters = new HashMap<String, String>();

		for (int i = 0; i < keyValues.length; i += 2) {
			parameters.put(keyValues[i], keyValues[i + 1]);
		}
		return parameters;
	}
}
