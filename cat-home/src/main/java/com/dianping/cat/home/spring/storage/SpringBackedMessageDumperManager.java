package com.dianping.cat.home.spring.storage;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.Resource;

import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.BlockDumperManager;
import com.dianping.cat.message.storage.BucketManager;
import com.dianping.cat.message.storage.MessageFinderManager;
import com.dianping.cat.message.storage.MessageDumper;
import com.dianping.cat.message.storage.MessageDumperManager;

import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.statistic.ServerStatisticManager;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Primary
@Component("messageDumperManager")
public class SpringBackedMessageDumperManager implements MessageDumperManager {
	private final Map<Integer, MessageDumper> dumpers = new LinkedHashMap<Integer, MessageDumper>();

	@Setter
	@Resource(name = "blockDumperManager")
	private BlockDumperManager blockDumperManager;

	@Setter
	@Resource(name = "local")
	private BucketManager bucketManager;

	@Setter
	@Resource(name = "messageFinderManager")
	private MessageFinderManager finderManager;

	@Setter
	@Resource(name = "serverConfigManager")
	private ServerConfigManager configManager;

	@Setter
	@Resource(name = "serverStatisticManager")
	private ServerStatisticManager statisticManager;

	@Override
	public synchronized void close(int hour) {
		MessageDumper dumper = dumpers.remove(hour);

		if (dumper != null) {
			try {
				dumper.awaitTermination(hour);
			} catch (InterruptedException e) {
				log.warn("SpringBackedMessageDumperManager.close interrupted.", e);
				Thread.currentThread().interrupt();
			}
		}
	}

	@Override
	public MessageDumper find(int hour) {
		return dumpers.get(hour);
	}

	@Override
	public MessageDumper findOrCreate(int hour) {
		MessageDumper dumper = dumpers.get(hour);

		if (dumper == null) {
			synchronized (this) {
				dumper = dumpers.get(hour);

				if (dumper == null) {
					dumper = newDumper();
					dumper.initialize(hour);
					dumpers.put(hour, dumper);

					SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
					log.info("Created message dumper {}.", sdf.format(new Date(TimeUnit.HOURS.toMillis(hour))));
				}
			}
		}
		return dumper;
	}

	private MessageDumper newDumper() {
		SpringBackedMessageDumper dumper = new SpringBackedMessageDumper();

		dumper.setBlockDumperManager(blockDumperManager);
		dumper.setBucketManager(bucketManager);
		dumper.setConfigManager(configManager);
		dumper.setFinderManager(finderManager);
		dumper.setStatisticManager(statisticManager);
		return dumper;
	}
}
