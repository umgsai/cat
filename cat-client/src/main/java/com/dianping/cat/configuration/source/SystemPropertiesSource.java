package com.dianping.cat.configuration.source;

import java.util.List;

import com.dianping.cat.configuration.ConfigureSource;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.configuration.model.entity.Host;
import com.dianping.cat.configuration.model.entity.Server;
import com.dianping.cat.support.Splitters;
import com.dianping.cat.support.StringUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class SystemPropertiesSource implements ConfigureSource<ClientConfig> {
	@Override
	public ClientConfig getConfig() throws Exception {
		ClientConfig config = new ClientConfig();
		boolean dirty = false;

		// host section
		String hostIp = System.getProperty("host.ip");

		if (StringUtils.isNotEmpty(hostIp)) {
			config.setHost(new Host().setIp(hostIp));
			dirty = true;
		}

		// server section
		String serverIps = System.getProperty("server.ips");
		String serverPort = System.getProperty("server.port");

		if (StringUtils.isNotEmpty(serverIps)) {
			List<String> ips = Splitters.by(',').trim().noEmptyItem().split(serverIps);
			int port = toInt(serverPort, 8080);

			for (String ip : ips) {
				config.addServer(new Server().setIp(ip).setHttpPort(port));
				dirty = true;
			}
		}

		if (dirty) {
			return config;
		} else {
			return null;
		}
	}

	private int toInt(String value, int defaultValue) {
		try {
			return Integer.parseInt(value);
		} catch (NumberFormatException e) {
			log.warn("SystemPropertiesSource.toInt failed.", e);
		}

		return defaultValue;
	}

	@Override
	public int getOrder() {
		return 200;
	}
}
