package com.dianping.cat.home.spring.storage;

import java.io.IOException;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.PathBuilder;
import com.dianping.cat.message.storage.TokenMapping;
import com.dianping.cat.message.storage.TokenMappingFactory;
import com.dianping.cat.message.storage.hdfs.HdfsSystemManager;
import com.dianping.cat.message.storage.hdfs.HdfsTokenMapping;

@Component("hdfsTokenMappingFactory")
public class HdfsTokenMappingFactory implements TokenMappingFactory {
	@Resource(name = "hdfsMessagePathBuilder")
	private PathBuilder pathBuilder;

	@Resource(name = "hdfsSystemManager")
	private HdfsSystemManager hdfsSystemManager;

	@Override
	public TokenMapping createTokenMapping(int hour, String ip) throws IOException {
		HdfsTokenMapping mapping = new HdfsTokenMapping();

		mapping.setPathBuilder(pathBuilder);
		mapping.setFileSystemManager(hdfsSystemManager);
		mapping.open(hour, ip);
		return mapping;
	}
}
