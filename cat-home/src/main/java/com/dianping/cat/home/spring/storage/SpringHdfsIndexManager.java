package com.dianping.cat.home.spring.storage;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.IndexFactory;
import com.dianping.cat.message.storage.hdfs.HdfsIndexManager;
import com.dianping.cat.message.storage.hdfs.HdfsSystemManager;
import com.dianping.cat.message.storage.hdfs.MessageConsumerFinder;

import com.dianping.cat.config.server.ServerConfigManager;

@Component("hdfsIndexManager")
public class SpringHdfsIndexManager extends HdfsIndexManager {
	@Resource(name = "serverConfigManager")
	private ServerConfigManager serverConfigManager;

	@Resource(name = "hdfsSystemManager")
	private HdfsSystemManager hdfsSystemManager;

	@Resource(name = "hdfsMessageConsumerFinder")
	private MessageConsumerFinder messageConsumerFinder;

	@Resource(name = "hdfsIndexFactory")
	private IndexFactory indexFactory;

	@PostConstruct
	public void configure() {
		setConfigManager(serverConfigManager);
		setFileSystemManager(hdfsSystemManager);
		setConsumerFinder(messageConsumerFinder);
		setIndexFactory(indexFactory);
		initialize();
	}
}
