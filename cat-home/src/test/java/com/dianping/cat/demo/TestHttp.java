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
package com.dianping.cat.demo;

import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.concurrent.CountDownLatch;

import org.junit.Test;
import com.dianping.cat.support.Threads;
import com.dianping.cat.support.Threads.Task;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TestHttp {

	@Test
	public void testManyThread() throws Exception {
		System.setProperty("devMode", "true");
		int size = 20;
		CountDownLatch latch = new CountDownLatch(size);
		for (int i = 0; i < size; i++) {
			Threads.forGroup("cat").start(new SendEvent(i, latch));
		}

		String timestamp = new SimpleDateFormat("MM-dd HH:mm:ss.SSS").format(new Date());

		System.out.println(String.format("[%s] [INFO] Press any key to stop server ... ", timestamp));
		System.in.read();
	}

	public static class SendEvent implements Task {

		private int index;

		private CountDownLatch latch;

		public SendEvent(int index, CountDownLatch latch) {
			this.index = index;
			this.latch = latch;
		}

		@Override
		public void run() {
			try {
				latch.countDown();
				latch.await();

				for (int i = 0; i < 1000000000; i++) {
					try {
						URLConnection connection = new URL("http://cat.qa.dianpingoa.com/cat/r/").openConnection();

						connection.setReadTimeout(3000);
						connection.setConnectTimeout(3000);
						String content;

						try (InputStream in = connection.getInputStream()) {
							content = new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8);
						}
						System.out.println(" id:" + index + " seq" + i + " length:" + content.length());
					} catch (Exception e) {
						log.warn("openConnection failed in SendEvent.run.", e);
					}
				}

				Thread.sleep(2000);
			} catch (Exception e) {
				log.warn("countDown failed in SendEvent.run.", e);
			}
		}

		@Override
		public String getName() {
			return "index:" + index;
		}

		@Override
		public void shutdown() {
		}
	}

}
