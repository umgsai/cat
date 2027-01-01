/*
 * Copyright (c) 2011-2018, Meituan Dianping. All Rights Reserved.
 *
 * Licensed to the Apache Software Foundation (ASF) under one or more
 * contributor license agreements. See the NOTICE file distributed with
 * this work for additional information regarding copyright ownership.
 * The ASF licenses this file to You under the Apache License, Version 2.0
 * (the "License"); you may not use this file except in compliance with
 * the License. You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.dianping.cat.task;

import com.dianping.cat.Cat;
import com.dianping.cat.helper.TimeHelper;
import com.dianping.cat.message.Transaction;
import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TimerSyncTask implements Task {
	private static final long DURATION = TimeHelper.ONE_MINUTE;

	private static TimerSyncTask instance = new TimerSyncTask();

	private static ExecutorService threadPool = Threads.forPool().getFixedThreadPool("Cat-ConfigSyncTask", 3);

	private static boolean started = false;

	private List<SyncHandler> handlers = new ArrayList<SyncHandler>();

	public static TimerSyncTask getInstance() {
		if (!started) {
			synchronized (TimerSyncTask.class) {
				if (!started) {
					Threads.forGroup("Cat").start(instance);

					started = true;
					log.info("TimerSyncTask started.");
				}
			}
		}
		return instance;
	}

	@Override
	public String getName() {
		return getClass().getSimpleName();
	}

	public void register(SyncHandler handler) {
		synchronized (this) {
			String name = handler.getName();

			for (int i = handlers.size() - 1; i >= 0; i--) {
				if (name.equals(handlers.get(i).getName())) {
					handlers.remove(i);
				}
			}
			handlers.add(handler);
			log.info("Registered timer sync handler, name={}, handlerCount={}.", name, handlers.size());
		}
	}

	@Override
	public void run() {
		boolean active = TimeHelper.sleepToNextMinute();

		while (active) {
			long current = System.currentTimeMillis();

			for (final SyncHandler handler : handlers) {
				threadPool.submit(new Runnable() {

					@Override
					public void run() {
						final Transaction t = Cat.newTransaction("TimerSync", handler.getName());

						try {
							handler.handle();
							t.setStatus(Transaction.SUCCESS);
						} catch (Exception e) {
							t.setStatus(e);
							log.error("Timer sync handler failed, name={}.", handler.getName(), e);
							Cat.logError(e);
						} finally {
							t.complete();
						}
					}
				});
			}

			long duration = System.currentTimeMillis() - current;

			try {
				if (duration < DURATION) {
					Thread.sleep(DURATION - duration);
				}
			} catch (InterruptedException e) {
				log.warn("TimerSyncTask interrupted, shutting down.", e);
				active = false;
			}
		}
		log.info("TimerSyncTask stopped.");
	}

	@Override
	public void shutdown() {
	}

	public interface SyncHandler {

		String getName();

		void handle() throws Exception;

	}

}
