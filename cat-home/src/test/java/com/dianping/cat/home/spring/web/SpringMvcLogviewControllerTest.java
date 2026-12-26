package com.dianping.cat.home.spring.web;

import java.util.HashMap;
import java.util.Map;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.helper.JsonBuilder;
import com.dianping.cat.report.service.ModelRequest;
import com.dianping.cat.report.service.ModelResponse;
import com.dianping.cat.report.service.ModelService;

public class SpringMvcLogviewControllerTest {

	private static class RecordingStringService implements ModelService<String> {
		private boolean m_eligible = true;

		private int m_invokeCount;

		private ModelRequest m_lastRequest;

		private String m_model;

		@Override
		public String getName() {
			return "logview";
		}

		@Override
		public ModelResponse<String> invoke(ModelRequest request) {
			m_invokeCount++;
			m_lastRequest = request;
			ModelResponse<String> response = new ModelResponse<String>();

			response.setModel(m_model);
			return response;
		}

		@Override
		public boolean isEligible(ModelRequest request) {
			return m_eligible;
		}
	}

	private static class Fixture {
		private final RecordingStringService service = new RecordingStringService();

		private final SpringMvcLogviewController controller = new SpringMvcLogviewController();

		private final SpringMvcControllerTestSupport.Dispatcher dispatcher = new SpringMvcControllerTestSupport.Dispatcher();

		private final SpringMvcControllerTestSupport.ResponseState state = new SpringMvcControllerTestSupport.ResponseState();

		private final Map<String, Object> attributes = new HashMap<String, Object>();

		Fixture() {
			SpringMvcControllerTestSupport.inject(controller, "serverConfigManager", new ServerConfigManager());
			SpringMvcControllerTestSupport.inject(controller, "jsonBuilder", new JsonBuilder());
			controller.setService(service);
		}
	}

	private static String currentMessageId() {
		int hour = (int) (System.currentTimeMillis() / 3600000L);

		return "cat-7f000001-" + hour + "-1";
	}

	@Test
	public void shouldRenderLogviewWithHeaderAndRewriteLinks() throws Exception {
		Fixture fixture = new Fixture();
		String messageId = currentMessageId();
		Map<String, String> params = SpringMvcControllerTestSupport.params("domain", "cat");

		fixture.service.m_model = "detail /cat/r/m/abc and /cat/r/m/def";

		fixture.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/cat/mvc/r/m/" + messageId, params, fixture.attributes,
		            fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));

		Assert.assertEquals(1, fixture.service.m_invokeCount);
		Assert.assertEquals("/jsp/spring/report/logview/logview.jsp", fixture.dispatcher.target);
		Assert.assertEquals(1, fixture.dispatcher.forwardCount);
		Assert.assertEquals("/cat", fixture.attributes.get("contextPath"));
		Assert.assertEquals("cat", fixture.attributes.get("domain"));
		Assert.assertEquals("All", fixture.attributes.get("ipAddress"));
		Assert.assertEquals("day", fixture.attributes.get("reportType"));
		Assert.assertEquals("", fixture.attributes.get("date"));
		Assert.assertEquals(messageId, fixture.attributes.get("messageId"));
		Assert.assertEquals(Boolean.FALSE, fixture.attributes.get("waterfall"));
		Assert.assertEquals(Boolean.TRUE, fixture.attributes.get("showHeader"));
		Assert.assertEquals("detail /cat/mvc/r/m/abc and /cat/mvc/r/m/def", fixture.attributes.get("logView"));
		Assert.assertEquals(messageId, fixture.service.m_lastRequest.getProperty("messageId"));
		Assert.assertEquals("false", fixture.service.m_lastRequest.getProperty("waterfall"));
		Assert.assertEquals("cat", fixture.service.m_lastRequest.getDomain());
	}

	@Test
	public void shouldReadTraceIdFromLegacyPathForHtmlAndVue() throws Exception {
		String messageId = currentMessageId();
		for (String action : new String[] { "view", "vueData" }) {
			Fixture fixture = new Fixture();
			fixture.service.m_model = "linked /cat/r/m/child";
			fixture.controller.logview(SpringMvcControllerTestSupport.request("/monitor", "/monitor/r/m/" + messageId,
					Map.of("op", action), fixture.attributes, fixture.dispatcher),
					SpringMvcControllerTestSupport.response(fixture.state));
			Assert.assertEquals(messageId, fixture.service.m_lastRequest.getProperty("messageId"));
			if ("view".equals(action)) {
				Assert.assertEquals("linked /monitor/mvc/r/m/child", fixture.attributes.get("logView"));
			} else {
				Assert.assertTrue(fixture.state.body.toString().contains("/monitor/mvc/vue/r/m/child"));
			}
		}
	}

	@Test
	public void shouldRenderFragmentWithoutHeaderAndPassWaterfall() throws Exception {
		Fixture fixture = new Fixture();
		String messageId = currentMessageId();

		fixture.service.m_model = "plain log";
		fixture.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/cat/mvc/r/m/" + messageId,
		            SpringMvcControllerTestSupport.params("header", "no", "waterfall", "true", "domain", "mobile"),
		            fixture.attributes, fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));

		Assert.assertEquals("/jsp/spring/report/logview/logviewFragment.jsp", fixture.dispatcher.target);
		Assert.assertEquals("mobile", fixture.attributes.get("domain"));
		Assert.assertEquals(Boolean.TRUE, fixture.attributes.get("waterfall"));
		Assert.assertEquals(Boolean.FALSE, fixture.attributes.get("showHeader"));
		Assert.assertEquals("true", fixture.service.m_lastRequest.getProperty("waterfall"));
	}

	@Test
	public void shouldTreatMessagesOutsideStorageWindowAsMissing() throws Exception {
		Fixture fixture = new Fixture();
		String messageId = "cat-7f000001-1-1";

		fixture.service.m_model = "should not be loaded";
		fixture.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/cat/mvc/r/m/" + messageId, new HashMap<String, String>(),
		            fixture.attributes, fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));

		Assert.assertEquals(0, fixture.service.m_invokeCount);
		Assert.assertNull(fixture.attributes.get("logView"));
		Assert.assertEquals("/jsp/spring/report/logview/logview.jsp", fixture.dispatcher.target);
	}

	@Test
	public void shouldReturnNullLogViewWhenServiceIneligible() throws Exception {
		Fixture fixture = new Fixture();
		String messageId = currentMessageId();

		fixture.service.m_eligible = false;
		fixture.service.m_model = "ignored";
		fixture.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/cat/mvc/r/m/" + messageId, new HashMap<String, String>(),
		            fixture.attributes, fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));

		Assert.assertEquals(0, fixture.service.m_invokeCount);
		Assert.assertNull(fixture.attributes.get("logView"));
	}

	@Test
	public void shouldHandleMalformedAndMissingMessageId() throws Exception {
		Fixture malformed = new Fixture();

		malformed.service.m_model = "ignored";
		malformed.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/cat/mvc/r/m/bad-id",
		            new HashMap<String, String>(), malformed.attributes, malformed.dispatcher),
		      SpringMvcControllerTestSupport.response(malformed.state));

		Assert.assertEquals(0, malformed.service.m_invokeCount);
		Assert.assertNull(malformed.attributes.get("logView"));
		Assert.assertEquals("bad-id", malformed.attributes.get("messageId"));

		Fixture missing = new Fixture();
		String messageId = currentMessageId();

		missing.service.m_model = "ignored";
		missing.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/other/path",
		            new HashMap<String, String>(), missing.attributes, missing.dispatcher),
		      SpringMvcControllerTestSupport.response(missing.state));

		Assert.assertEquals(0, missing.service.m_invokeCount);
		Assert.assertNull(missing.attributes.get("logView"));
		Assert.assertEquals("", missing.attributes.get("messageId"));
		Assert.assertNotNull(messageId);
	}

	@Test
	public void shouldWriteVueLogviewJsonWithRewrittenLinks() throws Exception {
		Fixture fixture = new Fixture();
		String messageId = currentMessageId();

		fixture.service.m_model = "see /cat/mvc/r/m/id1 and /cat/r/m/id2";
		fixture.controller.logview(
		      SpringMvcControllerTestSupport.request("/cat", "/cat/mvc/r/m/" + messageId,
		            SpringMvcControllerTestSupport.params("op", "vueData", "waterfall", "true"),
		            fixture.attributes, fixture.dispatcher),
		      SpringMvcControllerTestSupport.response(fixture.state));
		fixture.state.writer.flush();

		String body = fixture.state.body.toString();

		Assert.assertEquals("UTF-8", fixture.state.encoding);
		Assert.assertEquals("application/json;charset=UTF-8", fixture.state.contentType);
		Assert.assertEquals(0, fixture.dispatcher.forwardCount);
		Assert.assertTrue(body.contains("\"contextPath\":\"/cat\""));
		Assert.assertTrue(body.contains("\"domain\":\"cat\""));
		Assert.assertTrue(body.contains("\"messageId\":\"" + messageId + "\""));
		Assert.assertTrue(body.contains("\"waterfall\":true"));
		Assert.assertTrue(body.contains(
		      "\"logView\":\"see /cat/mvc/vue/r/m/id1 and /cat/mvc/vue/r/m/id2\""));
	}
}
