package com.dianping.cat.home.spring.storage;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.TokenMappingFactory;
import com.dianping.cat.message.storage.local.LocalTokenMappingManager;

@Component("localTokenMappingManager")
public class SpringLocalTokenMappingManager extends LocalTokenMappingManager {
	@Resource(name = "localTokenMappingFactory")
	private TokenMappingFactory tokenMappingFactory;

	@PostConstruct
	public void configure() {
		setTokenMappingFactory(tokenMappingFactory);
	}
}
