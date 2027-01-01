package com.dianping.cat.network;

import java.util.concurrent.ThreadFactory;
import java.util.concurrent.atomic.AtomicInteger;

public class DaemonThreadFactory implements ThreadFactory {
	private ThreadGroup threadGroup;

	private String name;

	private AtomicInteger index = new AtomicInteger();

	public DaemonThreadFactory(String name) {
		threadGroup = new ThreadGroup(name);
		this.name = name;
	}

	@Override
	public Thread newThread(Runnable r) {
		int nextIndex = index.getAndIncrement(); // always increase by one
		String threadName = name + "-" + nextIndex;
		Thread thread = new Thread(threadGroup, r, threadName);

		thread.setDaemon(true);
		return thread;
	}
}