package com.dianping.cat.mvc;

import javax.servlet.http.HttpServletRequest;

import org.apache.commons.lang3.math.NumberUtils;

public final class ApiPayloadBinder {
	private ApiPayloadBinder() {
	}

	public static void bind(HttpServletRequest request, ApiPayload payload) {
		payload.setMessageId(request.getParameter("messageId"));
		payload.setIpAddress(request.getParameter("ip"));
		payload.setWaterfall(Boolean.parseBoolean(request.getParameter("waterfall")));
		payload.setChannel(request.getParameter("channel"));
		payload.setCity(request.getParameter("city"));
		payload.setDatabase(request.getParameter("database"));
		payload.setMetricType(request.getParameter("metricType"));
		payload.setName(request.getParameter("name"));
		payload.setProvince(request.getParameter("province"));
		payload.setQueryType(request.getParameter("queryType"));
		payload.setThreadId(request.getParameter("thread"));
		payload.setType(request.getParameter("type"));
		String cdn = request.getParameter("cdn");
		if (cdn != null) {
			payload.setCdn(cdn);
		}
		payload.setMin(NumberUtils.toInt(request.getParameter("min"), -1));
		payload.setMax(NumberUtils.toInt(request.getParameter("max"), -1));
	}
}
