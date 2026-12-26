package com.dianping.cat.home.spring.web;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import javax.servlet.ServletConfig;
import javax.servlet.ServletContext;

import org.junit.Assert;
import org.junit.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import com.dianping.cat.home.spring.CatHomeSpringContextListener;

public class SpringMvcMigrationServletTest {
	@Test
	public void shouldResolveReportAndSystemRoutesUsingTheirServletMappings() {
		for (String path : new String[] { "/r/t", "/s/config", "/r/m/trace", "/r/model/event/orders/LAST" }) {
			for (String prefix : new String[] { "/monitor", "/monitor/mvc" }) {
				var request = SpringMvcControllerTestSupport.request("/monitor", prefix + path, Map.of(), Map.of(), null);
				Assert.assertEquals(prefix + path, path, SpringMvcRequestPath.resolve(request));
			}
		}
		for (String path : new String[] { "/r", "/s", "/r/", "/s/" }) {
			var request = SpringMvcControllerTestSupport.request("", path, Map.of(), Map.of(), null);
			Assert.assertEquals(path, SpringMvcRequestPath.resolve(request));
		}
	}

	@Test
	public void shouldRegisterReportAndSystemRoutesDuringServletInit() throws Exception {
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
			registerControllerBeans(context);
			context.refresh();

			SpringMvcMigrationServlet servlet = new SpringMvcMigrationServlet();

			servlet.init(servletConfig(context));

			Map<?, ?> routes = routes(servlet);

			for (String path : List.of("/r/home", "/r/p", "/r/t", "/r/e", "/r/h", "/r/m/*", "/r/model", "/r/model/*",
					"/r/matrix", "/r/dependency", "/r/cross", "/r/cache", "/r/state", "/r/statistics", "/r/alteration",
					"/r/monitor", "/r/alert", "/r/overload", "/r/storage", "/r/top", "/r/business",
					"/s/login", "/s/config", "/s/plugin", "/s/router", "/s/project", "/s/business", "/s/permission", "/s/launch")) {
				Assert.assertTrue("GET " + path, routes.containsKey(new SpringMvcMigrationServlet.RouteKey("GET", path)));
			}
			for (String path : List.of("/r/monitor", "/r/alteration", "/r/alert", "/r/statistics",
					"/s/login", "/s/config", "/s/business", "/s/permission")) {
				Assert.assertTrue("POST " + path, routes.containsKey(new SpringMvcMigrationServlet.RouteKey("POST", path)));
			}
		}
	}

	private void registerControllerBeans(AnnotationConfigApplicationContext context) {
		context.getBeanFactory().registerSingleton("springMvcAlterationController", new SpringMvcAlterationController());
		context.getBeanFactory().registerSingleton("springMvcAlertController", new SpringMvcAlertController());
		context.getBeanFactory().registerSingleton("springMvcBusinessController", new SpringMvcBusinessController());
		context.getBeanFactory().registerSingleton("springMvcBusinessReportController",
				new SpringMvcBusinessReportController());
		context.getBeanFactory().registerSingleton("springMvcCacheController", new SpringMvcCacheController());
		context.getBeanFactory().registerSingleton("springMvcConfigController", new SpringMvcConfigController());
		context.getBeanFactory().registerSingleton("springMvcCrossController", new SpringMvcCrossController());
		context.getBeanFactory().registerSingleton("springMvcDependencyController", new SpringMvcDependencyController());
		context.getBeanFactory().registerSingleton("springMvcEventController", new SpringMvcEventController());
		context.getBeanFactory().registerSingleton("springMvcHealthController", new SpringMvcHealthController());
		context.getBeanFactory().registerSingleton("springMvcHeartbeatController", new SpringMvcHeartbeatController());
		context.getBeanFactory().registerSingleton("springMvcHomeController", new SpringMvcHomeController());
		context.getBeanFactory().registerSingleton("springMvcLoginController", new SpringMvcLoginController());
		context.getBeanFactory().registerSingleton("springMvcLogviewController", new SpringMvcLogviewController());
		context.getBeanFactory().registerSingleton("springMvcMatrixController", new SpringMvcMatrixController());
		context.getBeanFactory().registerSingleton("springMvcModelController", new SpringMvcModelController());
		context.getBeanFactory().registerSingleton("springMvcMonitorController", new SpringMvcMonitorController());
		context.getBeanFactory().registerSingleton("springMvcOverloadController", new SpringMvcOverloadController());
		context.getBeanFactory().registerSingleton("springMvcPermissionController", new SpringMvcPermissionController());
		context.getBeanFactory().registerSingleton("springMvcPluginController", new SpringMvcPluginController());
		context.getBeanFactory().registerSingleton("springMvcProjectController", new SpringMvcProjectController());
		context.getBeanFactory().registerSingleton("springMvcProblemController", new SpringMvcProblemController());
		context.getBeanFactory().registerSingleton("springMvcRouterController", new SpringMvcRouterController());
		context.getBeanFactory().registerSingleton("springMvcStateController", new SpringMvcStateController());
		context.getBeanFactory().registerSingleton("springMvcStatisticsController", new SpringMvcStatisticsController());
		context.getBeanFactory().registerSingleton("springMvcStorageController", new SpringMvcStorageController());
		context.getBeanFactory().registerSingleton("springMvcTopController", new SpringMvcTopController());
		context.getBeanFactory().registerSingleton("springMvcVueController", new SpringMvcVueController());
		context.getBeanFactory().registerSingleton("springMvcTransactionController", new SpringMvcTransactionController());
	}

	private ServletConfig servletConfig(AnnotationConfigApplicationContext context) {
		ServletContext servletContext = (ServletContext) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { ServletContext.class }, new ServletContextHandler(context));

		return (ServletConfig) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { ServletConfig.class }, new InvocationHandler() {
					@Override
					public Object invoke(Object proxy, Method method, Object[] args) {
						if ("getServletContext".equals(method.getName())) {
							return servletContext;
						}
						if ("getServletName".equals(method.getName())) {
							return "spring-mvc-migration-servlet";
						}
						if ("getInitParameterNames".equals(method.getName())) {
							return Collections.emptyEnumeration();
						}
						return null;
					}
				});
	}

	private Map<?, ?> routes(SpringMvcMigrationServlet servlet) throws Exception {
		Field field = SpringMvcMigrationServlet.class.getDeclaredField("routes");

		field.setAccessible(true);
		return (Map<?, ?>) field.get(servlet);
	}

	private static class ServletContextHandler implements InvocationHandler {
		private final AnnotationConfigApplicationContext context;

		ServletContextHandler(AnnotationConfigApplicationContext context) {
			this.context = context;
		}

		@Override
		public Object invoke(Object proxy, Method method, Object[] args) {
			if ("getAttribute".equals(method.getName()) && CatHomeSpringContextListener.ATTRIBUTE_NAME.equals(args[0])) {
				return context;
			}
			if ("getInitParameterNames".equals(method.getName())) {
				return Collections.emptyEnumeration();
			}
			return null;
		}
	}
}
