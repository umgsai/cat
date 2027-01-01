package com.dianping.cat.home.spring.web;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

import jakarta.annotation.Resource;

import javax.servlet.RequestDispatcher;
import javax.servlet.ServletException;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;

import com.dianping.cat.system.page.login.service.Credential;
import com.dianping.cat.system.page.login.service.Session;
import com.dianping.cat.system.page.login.service.SigninContext;
import com.dianping.cat.system.page.login.service.SigninService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@Controller
public class SpringMvcLoginController {
	@Resource
	private SigninService signinService;

	@GetMapping("/s/login")
	public void login(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String op = request.getParameter("op");

		if ("logout".equals(op)) {
			signinService.signout(new SigninContext(request, response));
			response.sendRedirect(defaultReturnUrl(request));
		} else {
			forwardLogin(request, response, null);
		}
	}

	@PostMapping("/s/login")
	public void submit(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		String account = request.getParameter("account");
		String password = request.getParameter("password");

		if (StringUtils.isNotEmpty(account) && password != null) {
			Session session = signinService.signin(new SigninContext(request, response),
					new Credential(account, password));

			if (session != null) {
				log.info("User login succeeded on Spring MVC migration path, account={}.", account);
				response.sendRedirect(resolveReturnUrl(request));
				return;
			}
			log.warn("User login failed on Spring MVC migration path, account={}.", account);
		} else {
			log.warn("User login input is incomplete on Spring MVC migration path, accountPresent={}, passwordPresent={}.",
					account != null, password != null);
		}

		response.sendRedirect(loginUrl(request, "biz.login"));
	}

	private String defaultReturnUrl(HttpServletRequest request) {
		return request.getContextPath() + "/mvc/vue/s/config?op=projects";
	}

	private void forwardLogin(HttpServletRequest request, HttpServletResponse response, String error)
			throws ServletException, IOException {
		if (error != null) {
			request.setAttribute("loginError", error);
		}
		if (request.getAttribute("rtnUrl") == null) {
			request.setAttribute("rtnUrl", request.getParameter("rtnUrl"));
		}

		RequestDispatcher dispatcher = request.getRequestDispatcher("/mvc/vue/s/login");

		dispatcher.forward(request, response);
	}

	private String loginUrl(HttpServletRequest request, String error) {
		StringBuilder url = new StringBuilder(request.getContextPath()).append("/mvc/vue/s/login");
		String rtnUrl = request.getParameter("rtnUrl");
		boolean first = true;

		if (StringUtils.isNotEmpty(error)) {
			url.append(first ? '?' : '&').append("error=").append(URLEncoder.encode(error, StandardCharsets.UTF_8));
			first = false;
		}
		if (StringUtils.isNotEmpty(rtnUrl)) {
			url.append(first ? '?' : '&').append("rtnUrl=").append(URLEncoder.encode(rtnUrl, StandardCharsets.UTF_8));
		}
		return url.toString();
	}

	private String resolveReturnUrl(HttpServletRequest request) {
		String rtnUrl = request.getParameter("rtnUrl");
		String contextPath = request.getContextPath();

		if (rtnUrl == null || !rtnUrl.startsWith(contextPath + "/") || rtnUrl.startsWith("//")) {
			return defaultReturnUrl(request);
		}
		try {
			String path = URI.create(rtnUrl).normalize().getPath();
			if (!path.startsWith(contextPath + "/") || path.equals(contextPath + "/s/login")
					|| path.equals(contextPath + "/mvc/s/login") || path.equals(contextPath + "/mvc/vue/s/login")) {
				return defaultReturnUrl(request);
			}
		} catch (IllegalArgumentException e) {
			log.warn("SpringMvcLoginController.resolveReturnUrl failed.", e);
			return defaultReturnUrl(request);
		}
		return rtnUrl;
	}
}
