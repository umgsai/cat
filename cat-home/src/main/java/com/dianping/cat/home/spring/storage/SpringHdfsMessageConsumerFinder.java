package com.dianping.cat.home.spring.storage;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.hdfs.HdfsMessageConsumerFinder;
import com.dianping.cat.message.storage.hdfs.HdfsSystemManager;

@Component("hdfsMessageConsumerFinder")
public class SpringHdfsMessageConsumerFinder extends HdfsMessageConsumerFinder {
	@Resource(name = "hdfsSystemManager")
	private HdfsSystemManager hdfsSystemManager;

	@PostConstruct
	public void configure() {
		setFileSystemManager(hdfsSystemManager);
	}
}
