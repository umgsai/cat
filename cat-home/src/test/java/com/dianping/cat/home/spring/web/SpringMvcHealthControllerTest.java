package com.dianping.cat.home.spring.web;

import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

public class SpringMvcHealthControllerTest {

	@Test
	public void shouldReportHealthStatus() {
		Map<String, Object> model = new SpringMvcHealthController().health();

		Assert.assertEquals("UP", model.get("status"));
		Assert.assertEquals("spring-mvc-migration", model.get("runtime"));
		Assert.assertEquals(2, model.size());
	}
}
