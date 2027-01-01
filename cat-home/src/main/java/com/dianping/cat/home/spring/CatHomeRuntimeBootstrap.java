package com.dianping.cat.home.spring;

import java.util.concurrent.atomic.AtomicBoolean;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;

import org.springframework.stereotype.Component;
import com.dianping.cat.message.storage.clean.LogviewProcessor;

import com.dianping.cat.analysis.MessageConsumer;
import com.dianping.cat.analysis.TcpSocketReceiver;
import com.dianping.cat.config.server.ServerConfigManager;
import com.dianping.cat.report.alert.AlarmManager;
import com.dianping.cat.report.server.ServersUpdaterManager;
import com.dianping.cat.report.task.DefaultTaskConsumer;
import com.dianping.cat.report.task.reload.ReportReloadTask;
import com.dianping.cat.support.Threads;

import lombok.Setter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component("catHomeRuntimeBootstrap")
public class CatHomeRuntimeBootstrap {
	private final AtomicBoolean started = new AtomicBoolean();

	private final AtomicBoolean stopped = new AtomicBoolean();

	private Thread shutdownHook;

	@Setter
	@Resource(name = "alarmManager")
	private AlarmManager alarmManager;

	@Setter
	@Resource(name = "defaultTaskConsumer")
	private DefaultTaskConsumer taskConsumer;

	@Setter
	@Resource(name = "logviewProcessor")
	private LogviewProcessor logviewProcessor;

	@Setter
	@Resource(name = "messageConsumer")
	private MessageConsumer messageConsumer;

	@Setter
	@Resource(name = "reportReloadTask")
	private ReportReloadTask reportReloadTask;

	@Setter
	@Resource(name = "serverConfigManager")
	private ServerConfigManager serverConfigManager;

	@Setter
	@Resource(name = "serversUpdaterManager")
	private ServersUpdaterManager serversUpdaterManager;

	@Setter
	@Resource(name = "tcpSocketReceiver")
	private TcpSocketReceiver tcpSocketReceiver;

	@PreDestroy
	public void shutdown() {
		if (!started.get() || !stopped.compareAndSet(false, true)) {
			return;
		}

		try {
			messageConsumer.doCheckpoint();
		} catch (RuntimeException e) {
			log.warn("Unable to checkpoint message consumer during shutdown.", e);
		}
		tcpSocketReceiver.destroy();
		removeShutdownHook();
		log.info("CAT home runtime bootstrap stopped.");
	}

	@PostConstruct
	public void start() {
		if (!started.compareAndSet(false, true)) {
			return;
		}

		if (serversUpdaterManager == null) {
			throw new IllegalStateException("ServersUpdaterManager is required for CAT home runtime bootstrap.");
		}
		log.info("Resolved ServersUpdaterManager for CAT home runtime bootstrap.");

		registerShutdownHook();
		tcpSocketReceiver.init();
		Threads.forGroup("Cat").start(logviewProcessor);
		Threads.forGroup("Cat").start(reportReloadTask);
		log.info("isJobMachine: {}", serverConfigManager.isJobMachine());
		if (serverConfigManager.isJobMachine()) {
			Threads.forGroup("Cat").start(taskConsumer);
		}
		log.info("isAlertMachine: {}", serverConfigManager.isAlertMachine());
		if (serverConfigManager.isAlertMachine()) {
			alarmManager.startAlarm();
		}
		log.info("CAT home runtime bootstrap started.");
	}

	private void registerShutdownHook() {
		shutdownHook = new Thread(this::shutdown);
		Runtime.getRuntime().addShutdownHook(shutdownHook);
	}

	private void removeShutdownHook() {
		Thread hook = shutdownHook;

		if (hook == null || hook == Thread.currentThread()) {
			return;
		}

		try {
			Runtime.getRuntime().removeShutdownHook(hook);
		} catch (IllegalStateException e) {
			// JVM is already shutting down, so the hook no longer needs removal.
			log.warn("CatHomeRuntimeBootstrap.removeShutdownHook failed.", e);
		}
	}
}
