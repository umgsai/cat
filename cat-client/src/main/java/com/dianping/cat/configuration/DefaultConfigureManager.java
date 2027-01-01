package com.dianping.cat.configuration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.atomic.AtomicBoolean;

import com.dianping.cat.Cat;
import com.dianping.cat.component.ComponentContext;
import com.dianping.cat.component.lifecycle.Initializable;
import com.dianping.cat.component.lifecycle.LogEnabled;
import com.dianping.cat.component.lifecycle.Logger;
import com.dianping.cat.configuration.model.IEntity;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.configuration.model.entity.Domain;
import com.dianping.cat.configuration.model.entity.Host;
import com.dianping.cat.configuration.model.entity.Property;
import com.dianping.cat.configuration.model.entity.Server;
import com.dianping.cat.configuration.model.transform.BaseVisitor;
import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import lombok.extern.slf4j.Slf4j;

// Component
@Slf4j
public class DefaultConfigureManager implements ConfigureManager, Initializable, LogEnabled {
	private ClientConfig config = new ClientConfig();

	private List<Refreshable> refreshables = new ArrayList<>();

	private Logger logger;

	@Override
	public void enableLogging(Logger logger) {
		this.logger = logger;
	}

	@Override
	public boolean getBooleanProperty(String name, boolean defaultValue) {
		String property = getProperty(name, null);

		if (property != null) {
			try {
				return Boolean.valueOf(property);
			} catch (NumberFormatException e) {
				log.warn("DefaultConfigureManager.getBooleanProperty failed.", e);
			}
		}

		return defaultValue;
	}

	@Override
	public String getDomain() {
		return config.getDomain().getName();
	}

	@Override
	public double getDoubleProperty(String name, double defaultValue) {
		String property = getProperty(name, null);

		if (property != null) {
			try {
				return Double.parseDouble(property);
			} catch (NumberFormatException e) {
				log.warn("DefaultConfigureManager.getDoubleProperty failed.", e);
			}
		}

		return defaultValue;
	}

	@Override
	public Host getHost() {
		return config.getHost();
	}

	@Override
	public int getIntProperty(String name, int defaultValue) {
		String property = getProperty(name, null);

		if (property != null) {
			try {
				return Integer.parseInt(property);
			} catch (NumberFormatException e) {
				log.warn("DefaultConfigureManager.getIntProperty failed.", e);
			}
		}

		return defaultValue;
	}

	@Override
	public long getLongProperty(String name, long defaultValue) {
		String property = getProperty(name, null);

		if (property != null) {
			try {
				return Long.parseLong(property);
			} catch (NumberFormatException e) {
				log.warn("DefaultConfigureManager.getLongProperty failed.", e);
			}
		}

		return defaultValue;
	}

	@Override
	public String getProperty(String name, String defaultValue) {
		Property property = config.findProperty(name);

		if (property != null) {
			return property.getValue();
		}

		return defaultValue;
	}

	@Override
	public List<Server> getServers() {
		return config.getServers();
	}

	@Override
	@SuppressWarnings("rawtypes")
	public void initialize(ComponentContext ctx) {
		List<ConfigureSource> sources = ctx.lookupList(ConfigureSource.class);

		Collections.sort(sources, new Comparator<ConfigureSource>() {
			@Override
			public int compare(ConfigureSource o1, ConfigureSource o2) {
				return o1.getOrder() - o2.getOrder();
			}
		});

		for (ConfigureSource source : sources) {
			try {
				IEntity config = source.getConfig();

				if (config != null) {
					config.accept(new ConfigureApplier());
				}
			} catch (Exception e) {
				logger.warn(e, "Error when getting configure from %s", source.getClass());
			}
		}

		this.config.accept(new ConfigureValidator());

		for (ConfigureSource source : sources) {
			if (source instanceof Refreshable) {
				refreshables.add((Refreshable) source);
			}
		}

		if (!Cat.getBootstrap().isTestMode()) {
			if (!refreshables.isEmpty()) {
				Threads.forGroup("Cat").start(new ConfigureRefresher());
			}
		}
	}

	@Override
	public boolean isEnabled() {
		return config.isEnabled();
	}

	@Override
	public String toString() {
		StringBuilder sb = new StringBuilder(256);
		Host host = config.getHost();

		sb.append("domain: ").append(config.getDomain().getName()).append(", ");
		sb.append("host: ").append(host.getIp()).append('(').append(host.getName()).append("), ");
		sb.append("servers: ");

		for (Server server : config.getServers()) {
			sb.append(server.getIp()).append(':').append(server.getPort());
			sb.append('/').append(server.getHttpPort()).append(", ");
		}

		return sb.substring(0, sb.length() - 2);
	}

	private class ConfigureApplier extends BaseVisitor {
		@Override
		public void visitConfig(ClientConfig config) {
			if (config.getHost() != null) {
				visitHost(config.getHost());
			}

			if (config.getDomain() != null) {
				visitDomain(config.getDomain());
			}

			if (DefaultConfigureManager.this.config.getServers().isEmpty()) {
				for (Server server : config.getServers()) {
					visitServer(server);
				}
			}

			for (Property property : config.getProperties().values()) {
				visitProperty(property);
			}
		}

		@Override
		public void visitDomain(Domain domain) {
			Domain d = config.getDomain();

			if (d == null) {
				d = new Domain().setName(domain.getName()).setTenantToken(domain.getTenantToken());

				config.setDomain(d);
			}
		}

		@Override
		public void visitHost(Host host) {
			Host h = config.getHost();

			if (h == null) {
				h = new Host().setIp(host.getIp());

				config.setHost(host);
			}
		}

		@Override
		public void visitProperty(Property property) {
			Property p = config.findOrCreateProperty(property.getName());

			p.setValue(property.getValue());
		}

		@Override
		public void visitServer(Server server) {
			if (server.isEnabled()) {
				Server s = config.findOrCreateServer(server.getIp());

				s.setIp(server.getIp());
				s.setPort(server.getPort());
				s.setHttpPort(server.getHttpPort());
			}
		}
	}

	private class ConfigureRefresher implements Task {
		private AtomicBoolean enabled = new AtomicBoolean(true);

		private CountDownLatch latch = new CountDownLatch(1);

		@Override
		public String getName() {
			return getClass().getSimpleName();
		}

		private void refresh() {
			for (Refreshable refreshable : refreshables) {
				try {
					ClientConfig config = refreshable.refresh(DefaultConfigureManager.this.config);

					config.accept(new ConfigureApplier());
				} catch (Exception e) {
					log.warn("ConfigureRefresher.refresh failed.", e);
					Cat.logError(e);
				}
			}
		}

		@Override
		public void run() {
			long interval = 60 * 1000L;

			try {
				Threads.sleep(enabled, interval);

				while (enabled.get()) {
					long now = System.currentTimeMillis();

					refresh();

					Threads.sleep(enabled, now + interval - System.currentTimeMillis());
				}
			} catch (InterruptedException e) {
				log.warn("ConfigureRefresher.run interrupted.", e);
			} finally {
				latch.countDown();
			}
		}

		@Override
		public void shutdown() {
			enabled.set(false);

			try {
				latch.await();
			} catch (InterruptedException e) {
				log.warn("ConfigureRefresher.shutdown interrupted.", e);
			}
		}
	}

	// check if the ClientConfig is well prepared
	// DISABLE CAT if anything required is missing
	private static class ConfigureValidator extends BaseVisitor {
		@Override
		public void visitConfig(ClientConfig config) {
			if (config.getDomain() == null) {
				config.setDomain(new Domain().setName("Unknown"));
			}

			if (config.getHost() == null) {
				Host host = new Host();

				host.setIp(NetworkInterfaceManager.INSTANCE.getLocalHostAddress());
				host.setName(NetworkInterfaceManager.INSTANCE.getLocalHostName());
				config.setHost(host);
			}

			if (config.getServers().isEmpty()) {
				config.setEnabled(false);
			}
		}
	}
}
