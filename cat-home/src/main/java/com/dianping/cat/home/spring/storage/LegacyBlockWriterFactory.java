package com.dianping.cat.home.spring.storage;

import java.util.concurrent.BlockingQueue;

import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.Block;
import com.dianping.cat.message.storage.BlockWriter;
import com.dianping.cat.message.storage.BlockWriterFactory;
import com.dianping.cat.message.storage.BucketManager;
import com.dianping.cat.message.storage.internals.DefaultBlockWriter;

import com.dianping.cat.statistic.ServerStatisticManager;

@Component("legacyBlockWriterFactory")
public class LegacyBlockWriterFactory implements BlockWriterFactory {
	@Resource(name = "local")
	private BucketManager localBucketManager;

	@Resource(name = "serverStatisticManager")
	private ServerStatisticManager serverStatisticManager;

	@Override
	public BlockWriter createBlockWriter(int hour, int index, BlockingQueue<Block> queue) {
		DefaultBlockWriter writer = new DefaultBlockWriter();

		writer.setBucketManager(localBucketManager);
		writer.setStatisticManager(serverStatisticManager);
		writer.initialize(hour, index, queue);
		return writer;
	}
}
