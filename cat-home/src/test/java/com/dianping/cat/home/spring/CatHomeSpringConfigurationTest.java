package com.dianping.cat.home.spring;

import java.lang.reflect.Field;

import org.junit.Assert;
import org.junit.Test;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.util.ReflectionUtils;

import com.dianping.cat.home.spring.web.SpringMvcOverloadController;
import com.dianping.cat.home.spring.web.SpringMvcPermissionController;
import com.dianping.cat.report.page.overload.task.TableCapacityService;
import com.dianping.cat.system.page.config.ConfigHtmlParser;
import com.dianping.cat.system.page.permission.ResourceConfigManager;
import com.dianping.cat.system.page.permission.UserConfigManager;

public class CatHomeSpringConfigurationTest {
	@Test
	public void shouldInjectPermissionAndOverloadServices() {
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
			// Register ready instances so the config managers do not start database refresh tasks.
			var factory = context.getBeanFactory();
			factory.registerSingleton("configHtmlParser", new ConfigHtmlParser());
			factory.registerSingleton("resourceConfigManager", new ResourceConfigManager());
			factory.registerSingleton("userConfigManager", new UserConfigManager());
			factory.registerSingleton("tableCapacityService", new TableCapacityService());
			context.register(SpringMvcPermissionController.class, SpringMvcOverloadController.class);
			context.refresh();

			SpringMvcPermissionController permission = context.getBean(SpringMvcPermissionController.class);
			assertInjected(permission, context.getBean("configHtmlParser"));
			assertInjected(permission, context.getBean("resourceConfigManager"));
			assertInjected(permission, context.getBean("userConfigManager"));
			assertInjected(context.getBean(SpringMvcOverloadController.class), context.getBean("tableCapacityService"));
		}
	}

	private void assertInjected(Object controller, Object dependency) {
		Field field = ReflectionUtils.findField(controller.getClass(), null, dependency.getClass());
		Assert.assertNotNull(field);
		ReflectionUtils.makeAccessible(field);
		Assert.assertSame(dependency, ReflectionUtils.getField(field, controller));
	}

	@Test
	public void shouldRefreshBeanDefinitionsWithFullComponentScan() {
		try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
			context.getDefaultListableBeanFactory().setAllowBeanDefinitionOverriding(false);
			context.addBeanFactoryPostProcessor(beanFactory -> {
				for (String beanName : beanFactory.getBeanDefinitionNames()) {
					BeanDefinition beanDefinition = beanFactory.getBeanDefinition(beanName);

					beanDefinition.setLazyInit(true);
				}
			});
			context.register(CatHomeSpringConfiguration.class);
			context.refresh();

			Assert.assertTrue(context.containsBeanDefinition("catHomeSpringConfiguration"));
			Assert.assertTrue(context.containsBeanDefinition("catHomeDatabaseConfiguration"));
			Assert.assertTrue(context.containsBeanDefinition("catHomeRuntimeBootstrap"));
			Assert.assertTrue(context.containsBeanDefinition("springMvcHomeController"));
			Assert.assertTrue(context.containsBeanDefinition("springMvcConfigController"));
			Assert.assertTrue(context.containsBeanDefinition("configHtmlParser"));
			Assert.assertTrue(context.containsBeanDefinition("springMvcTransactionController"));
			Assert.assertTrue(context.containsBeanDefinition("springMvcEventController"));
			Assert.assertTrue(context.containsBeanDefinition("springMvcProblemController"));
			Assert.assertFalse(context.containsBeanDefinition("transactionHandler"));
			Assert.assertFalse(context.containsBeanDefinition("eventHandler"));
			Assert.assertFalse(context.containsBeanDefinition("problemHandler"));
			Assert.assertFalse(context.containsBeanDefinition("homeHandler"));
			Assert.assertFalse(context.containsBeanDefinition("homeJspViewer"));
			Assert.assertFalse(context.containsBeanDefinition("systemConfigHandler"));
			Assert.assertFalse(context.containsBeanDefinition("systemConfigJspViewer"));
			Assert.assertFalse(context.containsBeanDefinition("globalConfigProcessor"));
			Assert.assertFalse(context.containsBeanDefinition("payloadNormalizer"));
			Assert.assertFalse(context.containsBeanDefinition("reportModelDependencies"));
			Assert.assertFalse(context.containsBeanDefinition("springMvcMigrationConfiguration"));
			Assert.assertFalse(context.containsBeanDefinition("springStorageComponentConfiguration"));
		}
	}

	@Test
	public void shouldUseOnlyRootComponentScanPackage() {
		ComponentScan componentScan = CatHomeSpringConfiguration.class.getAnnotation(ComponentScan.class);

		Assert.assertNotNull(componentScan);
		Assert.assertArrayEquals(new String[] { "com.dianping.cat" }, componentScan.value());
		Assert.assertEquals(0, componentScan.basePackages().length);
		Assert.assertEquals(0, componentScan.basePackageClasses().length);
		Assert.assertEquals(0, componentScan.includeFilters().length);
		Assert.assertEquals(0, componentScan.excludeFilters().length);
		Assert.assertTrue(componentScan.useDefaultFilters());
	}
}
