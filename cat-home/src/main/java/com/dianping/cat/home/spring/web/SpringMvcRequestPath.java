package com.dianping.cat.home.spring.web;

import javax.servlet.http.HttpServletRequest;

final class SpringMvcRequestPath {
	private SpringMvcRequestPath() {
	}

	static String resolve(HttpServletRequest request) {
		String servletPath = request.getServletPath();
		String pathInfo = request.getPathInfo();

		// /mvc/* supplies the whole route in pathInfo. /r/* and /s/* split it across both fields.
		String prefix = servletPath == null || "/mvc".equals(servletPath) ? "" : servletPath;
		String path = pathInfo == null ? prefix : prefix + pathInfo;
		return path.isEmpty() ? "/" : path;
	}
}
