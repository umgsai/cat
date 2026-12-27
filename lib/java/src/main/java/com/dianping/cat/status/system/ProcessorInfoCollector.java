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
package com.dianping.cat.status.system;

import com.dianping.cat.status.AbstractCollector;

import java.lang.management.ManagementFactory;
import java.lang.management.OperatingSystemMXBean;
import java.util.LinkedHashMap;
import java.util.Map;

public class ProcessorInfoCollector extends AbstractCollector {

    private long lastProcessCputime = 0;

    private Map<String, Number> doProcessCollect() {
        Map<String, Number> map = new LinkedHashMap<>();
        OperatingSystemMXBean operatingSystem = ManagementFactory.getOperatingSystemMXBean();
        map.put("system.load.average", operatingSystem.getSystemLoadAverage());

        if (operatingSystem instanceof com.sun.management.OperatingSystemMXBean os) {
            map.put("cpu.system.load.percent", os.getCpuLoad() * 100);
            map.put("cpu.jvm.load.percent", os.getProcessCpuLoad() * 100);
            map.put("system.process.used.phyical.memory", os.getTotalMemorySize() - os.getFreeMemorySize());
            map.put("system.process.used.swap.size", os.getTotalSwapSpaceSize() - os.getFreeSwapSpaceSize());
            long processCpuTime = os.getProcessCpuTime();
            if (processCpuTime >= 0) {
                long millis = processCpuTime / 1_000_000;
                map.put("jvm.process.cputime", millis - lastProcessCputime);
                lastProcessCputime = millis;
            }
        }
        if (operatingSystem instanceof com.sun.management.UnixOperatingSystemMXBean unix) {
            map.put("jvm.process.filedescriptors", unix.getOpenFileDescriptorCount());
        }
        return map;
    }

    @Override
    public String getId() {
        return "system.process";
    }

    @Override
    public Map<String, String> getProperties() {
        Map<String, Number> map = doProcessCollect();

        return convert(map);
    }

}
