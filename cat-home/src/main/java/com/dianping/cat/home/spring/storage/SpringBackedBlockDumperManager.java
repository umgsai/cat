package com.dianping.cat.home.spring.storage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.Resource;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.BlockDumper;
import com.dianping.cat.message.storage.BlockDumperManager;
import com.dianping.cat.message.storage.BucketManager;

import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Primary
@Component("blockDumperManager")
public class SpringBackedBlockDumperManager implements BlockDumperManager {
	private final Map<Integer, BlockDumper> dumpers = new LinkedHashMap<Integer, BlockDumper>();

	@Setter
	@Resource(name = "local")
	private BucketManager bucketManager;

	@Setter
	@Resource(name = "serverConfigManager")
	private ServerConfigManager configManager;

	@Setter
	@Resource(name = "serverStatisticManager")
	private ServerStatisticManager statisticManager;

	@Override
	public synchronized void close(int hour) {
		BlockDumper dumper = dumpers.remove(hour);

		if (dumper != null) {
			try {
				dumper.awaitTermination();
			} catch (InterruptedException e) {
				log.warn("SpringBackedBlockDumperManager.close interrupted.", e);
				Thread.currentThread().interrupt();
			}
		}
	}

	@Override
	public BlockDumper findOrCreate(int hour) {
		BlockDumper dumper = dumpers.get(hour);

		if (dumper == null) {
			synchronized (this) {
				dumper = dumpers.get(hour);

				if (dumper == null) {
					dumper = newDumper();
					dumper.initialize(hour);
					dumpers.put(hour, dumper);

					SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
					log.info("Created block dumper {}.", sdf.format(new Date(TimeUnit.HOURS.toMillis(hour))));
				}
			}
		}
		return dumper;
	}

	private BlockDumper newDumper() {
		SpringBackedBlockDumper dumper = new SpringBackedBlockDumper();

		dumper.setBucketManager(bucketManager);
		dumper.setConfigManager(configManager);
		dumper.setStatisticManager(statisticManager);
		return dumper;
	}
}
