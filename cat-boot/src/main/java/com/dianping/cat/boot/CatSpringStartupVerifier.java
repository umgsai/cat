package com.dianping.cat.boot;

import org.springframework.context.ApplicationContext;

import lombok.extern.slf4j.Slf4j;

@Slf4j
final class CatSpringStartupVerifier {
	static void log(ApplicationContext applicationContext) {
		log.info("Spring context initialized, id={}, cat.home={}, cat.log.path={}, server.port={}",
				applicationContext.getId(), System.getProperty("cat.home"), System.getProperty("cat.log.path"),
				System.getProperty("server.port", "8080"));
	}

	private CatSpringStartupVerifier() {
	}
}
