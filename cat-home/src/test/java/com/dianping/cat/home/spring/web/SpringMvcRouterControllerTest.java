package com.dianping.cat.home.spring.web;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import javax.servlet.http.HttpServletRequest;

import org.junit.Assert;
import org.junit.Test;

import com.dianping.cat.config.sample.SampleConfigManager;
import com.dianping.cat.config.server.ServerFilterConfigManager;
import com.dianping.cat.configuration.model.ClientConfigHelper;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.home.router.entity.Server;
import com.dianping.cat.system.page.router.config.RouterConfigHandler;
import com.dianping.cat.system.page.router.config.RouterConfigManager;
import com.dianping.cat.system.page.router.service.CachedRouterConfigService;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SpringMvcRouterControllerTest {
	@Test
	public void shouldLaunchWithEnabledServersInConfiguredOrder() throws Exception {
		ClientConfig source = ClientConfigHelper.fromXml("""
				<config><servers>
				  <server ip="10.0.0.2" port="3020" http-port="8090"/>
				  <server ip="10.0.0.3" enabled="false"/>
				  <server ip="10.0.0.4" port="0"/>
				  <server ip="10.0.0.5" http-port="65536"/>
				  <server ip="10.0.0.1" port="2280" http-port="8080"/>
				</servers></config>
				""");
		var state = new SpringMvcControllerTestSupport.ResponseState();
		controller().writeLaunchConfig(source.getServers(), SpringMvcControllerTestSupport.response(state));

		Assert.assertEquals(200, state.status);
		Assert.assertEquals("application/xml;charset=utf-8", state.contentType);
		ClientConfig config = ClientConfigHelper.fromXml(state.body.toString());
		Assert.assertEquals("client", config.getDynamicAttribute("mode"));
		Assert.assertEquals(2, config.getServers().size());
		var first = config.getServers().get(0);
		Assert.assertEquals("10.0.0.2", first.getIp());
		Assert.assertEquals(3020, first.getPort());
		Assert.assertEquals(8090, first.getHttpPort());
		Assert.assertEquals("10.0.0.1", config.getServers().get(1).getIp());
	}

	@Test
	public void shouldReturnUnavailableWhenNoServerIsUsable() throws Exception {
		var state = new SpringMvcControllerTestSupport.ResponseState();
		controller().writeLaunchConfig(List.of(), SpringMvcControllerTestSupport.response(state));
		Assert.assertEquals(503, state.status);
		Assert.assertEquals("", state.body.toString());
	}

	@Test
	public void shouldDefaultToApiAction() {
		SpringMvcRouterController controller = controller();

		Assert.assertEquals("api", controller.action(request(Collections.<String, String>emptyMap())));
		Assert.assertEquals("api", controller.action(request(Collections.singletonMap("op", ""))));
		Assert.assertEquals(" ", controller.action(request(Collections.singletonMap("op", " "))));
		Assert.assertEquals("\t", controller.action(request(Collections.singletonMap("op", "\t"))));
		Assert.assertEquals("json", controller.action(request(Collections.singletonMap("op", "json"))));
		Assert.assertEquals("properties", controller.action(request(Collections.singletonMap("op", "properties"))));
	}

	@Test
	public void shouldBuildServerString() {
		SpringMvcRouterController controller = controller();

		Assert.assertEquals("10.1.1.1:2280;10.1.1.2:2280;",
				controller.buildServerStr(Arrays.asList(new Server().setId("10.1.1.1").setPort(2280),
						new Server().setId("10.1.1.2").setPort(2280))));
	}

	@Test
	public void shouldBuildRouterConfigWithYesterdayPeriod() {
		SpringMvcRouterController controller = controller();
		StubRouterConfigHandler handler = new StubRouterConfigHandler(true);

		controller.setRouterConfigHandler(handler);

		Assert.assertEquals("true", controller.buildRouterConfig());
		Assert.assertNotNull(handler.getPeriod());
	}

	@Test
	public void shouldBuildRouterProperties() {
		SpringMvcRouterController controller = controller();
		Map<String, String> properties = Collections.singletonMap("routers", "127.0.0.1:2280;");

		Assert.assertEquals("{routers=127.0.0.1:2280;}", controller.formatProperties(properties));
	}

	@Test
	public void shouldReturnFalseWhenRouterBuildFails() {
		SpringMvcRouterController controller = controller();

		controller.setRouterConfigHandler(new StubRouterConfigHandler(false));

		Assert.assertEquals("false", controller.buildRouterConfig());
	}

	private SpringMvcRouterController controller() {
		SpringMvcRouterController controller = new SpringMvcRouterController();

		inject(controller, "cachedRouterConfigService", new CachedRouterConfigService());
		inject(controller, "routerConfigManager", new RouterConfigManager());
		inject(controller, "sampleConfigManager", new SampleConfigManager());
		inject(controller, "serverFilterConfigManager", new ServerFilterConfigManager());
		inject(controller, "routerConfigHandler", new StubRouterConfigHandler(true));
		return controller;
	}

	private void inject(Object target, String field, Object value) {
		try {
			Field declaredField = target.getClass().getDeclaredField(field);

			declaredField.setAccessible(true);
			declaredField.set(target, value);
		} catch (Exception e) {
			log.warn("SpringMvcRouterControllerTest.inject failed.", e);
			throw new AssertionError(e);
		}
	}

	private HttpServletRequest request(Map<String, String> parameters) {
		return (HttpServletRequest) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { HttpServletRequest.class }, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getParameter".equals(method.getName())) {
							return parameters.get(args[0]);
						}
						if ("toString".equals(method.getName())) {
							return "SpringMvcRouterControllerTestRequest";
						}
						return null;
					}
				});
	}

	private static class StubRouterConfigHandler extends RouterConfigHandler {
		private final boolean result;

		@Getter(AccessLevel.PACKAGE)
		private Date period;

		StubRouterConfigHandler(boolean result) {
			this.result = result;
		}

		@Override
		public boolean updateRouterConfig(Date period) {
			this.period = period;
			return result;
		}
	}
}
