package com.dianping.cat.home.spring;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;

import org.springframework.context.annotation.AnnotationConfigApplicationContext;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CatHomeSpringContextListener implements ServletContextListener {
	public static final String ATTRIBUTE_NAME = CatHomeSpringContextListener.class.getName() + ".context";

	private AnnotationConfigApplicationContext m_context;

	@Override
	public void contextInitialized(ServletContextEvent event) {
		AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext();

		try {
			context.register(CatHomeSpringConfiguration.class);
			context.refresh();
			event.getServletContext().setAttribute(ATTRIBUTE_NAME, context);
			m_context = context;
			log.info("CAT home Spring context initialized, beanCount={}.", context.getBeanDefinitionCount());
		} catch (RuntimeException | Error e) {
			log.error("Failed to initialize CAT home Spring context.", e);
			context.close();
			throw e;
		}
	}

	@Override
	public void contextDestroyed(ServletContextEvent event) {
		event.getServletContext().removeAttribute(ATTRIBUTE_NAME);

		if (m_context != null) {
			m_context.close();
			log.info("CAT home Spring context closed.");
		}
	}
}
