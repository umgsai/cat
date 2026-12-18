package com.dianping.cat.home.spring.web;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

public class SpringMvcVueControllerTest {

	@Test
	public void shouldForwardToVueEntryPage() throws Exception {
		SpringMvcVueController controller = new SpringMvcVueController();
		SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();
		SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();
		javax.servlet.http.HttpServletRequest request = SpringMvcControllerTestSupport.request(new HashMap<String, String>(),
		      new HashMap<String, Object>(), "/cat/mvc/vue", dispatcher);
		javax.servlet.http.HttpServletResponse response = SpringMvcControllerTestSupport.response(state);

		controller.vue(request, response);

		Assert.assertEquals("/assets/vue/index.html", dispatcher.target);
		Assert.assertEquals(1, dispatcher.forwardCount);
		Assert.assertSame(response, dispatcher.lastResponse);
	}
}
