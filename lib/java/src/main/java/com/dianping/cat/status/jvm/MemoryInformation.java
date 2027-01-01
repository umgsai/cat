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
package com.dianping.cat.status.jvm;

import javax.management.MBeanServer;
import javax.management.ObjectName;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryPoolMXBean;
import java.lang.management.MemoryUsage;

import com.dianping.cat.log.CatLogger;

import lombok.Getter;

public class MemoryInformation {
    @Getter
    private final long usedMemory;
    @Getter
    private final long maxMemory;
    @Getter
    private final long usedOldGen;
    @Getter
    private final long maxOldGen;
    @Getter
    private final long usedPermGen;
    @Getter
    private final long maxPermGen;
    @Getter
    private final long usedEdenSpace;
    @Getter
    private final long maxEdenSpace;
    @Getter
    private final long usedSurvivorSpace;
    @Getter
    private final long maxSurvivorSpace;
    @Getter
    private final long usedMetaSpace;
    private final long maxMetaSpace;
    @Getter
    private final long usedNonHeapMemory;
    @Getter
    private final long maxNonHeapMemory;
    @Getter
    private long usedCodeCache;
    private long maxCodeCache;
    private MBeanServer mbeanServer = ManagementFactory.getPlatformMBeanServer();
    private static final String DIRECT_BUFFER_MBEAN = "java.nio:type=BufferPool,name=direct";
    private static final String MAPPED_BUFFER_MBEAN = "java.nio:type=BufferPool,name=mapped";

    public MemoryInformation() {
        usedMemory = Runtime.getRuntime().totalMemory() - Runtime.getRuntime().freeMemory();
        maxMemory = Runtime.getRuntime().maxMemory();
        final MemoryPoolMXBean permGenMemoryPool = getPermGenMemoryPool();

        if (permGenMemoryPool != null) {
            final MemoryUsage usage = permGenMemoryPool.getUsage();
            usedPermGen = usage.getUsed();
            maxPermGen = usage.getMax();
        } else {
            usedPermGen = 0;
            maxPermGen = 0;
        }

        final MemoryPoolMXBean metaSpaceMemoryPool = getMetaspaceMemoryPool();

        if (metaSpaceMemoryPool != null) {
            final MemoryUsage usage = metaSpaceMemoryPool.getUsage();
            usedMetaSpace = usage.getUsed();
            maxMetaSpace = usage.getMax();
        } else {
            usedMetaSpace = 0;
            maxMetaSpace = 0;
        }

        final MemoryPoolMXBean codeCacheMemoryPool = getCodeCacheMemoryPool();
        if (codeCacheMemoryPool != null) {
            final MemoryUsage usage = codeCacheMemoryPool.getUsage();
            usedCodeCache = usage.getUsed();
            maxCodeCache = usage.getMax();
        } else {
            usedCodeCache = 0;
            maxCodeCache = 0;
        }

        final MemoryPoolMXBean oldGenMemoryPool = getOldGenMemoryPool();
        if (oldGenMemoryPool != null) {
            final MemoryUsage usage = oldGenMemoryPool.getUsage();
            usedOldGen = usage.getUsed();
            maxOldGen = usage.getMax();
        } else {
            usedOldGen = 0;
            maxOldGen = 0;
        }

        final MemoryPoolMXBean edenSpaceMemoryPool = getEdenSpacePool();
        if (edenSpaceMemoryPool != null) {
            final MemoryUsage usage = edenSpaceMemoryPool.getUsage();
            usedEdenSpace = usage.getUsed();
            maxEdenSpace = usage.getMax();
        } else {
            usedEdenSpace = 0;
            maxEdenSpace = 0;
        }

        final MemoryPoolMXBean survivorSpacePool = getSurvivorSpaceMemoryPool();
        if (survivorSpacePool != null) {
            final MemoryUsage usage = survivorSpacePool.getUsage();
            usedSurvivorSpace = usage.getUsed();
            maxSurvivorSpace = usage.getMax();
        } else {
            usedSurvivorSpace = 0;
            maxSurvivorSpace = 0;
        }

        final MemoryUsage nonHeapMemoryUsage = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();

        usedNonHeapMemory = nonHeapMemoryUsage.getUsed();
        maxNonHeapMemory = nonHeapMemoryUsage.getMax();
    }

    private MemoryPoolMXBean getCodeCacheMemoryPool() {
        for (final MemoryPoolMXBean memoryPool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (memoryPool.getName().endsWith("Code Cache")) {
                return memoryPool;
            }
        }
        return null;
    }

    private MemoryPoolMXBean getEdenSpacePool() {
        for (final MemoryPoolMXBean memoryPool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (memoryPool.getName().endsWith("Eden Space")) {
                return memoryPool;
            }
        }
        return null;
    }

    private MemoryPoolMXBean getMetaspaceMemoryPool() {
        for (final MemoryPoolMXBean memoryPool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (memoryPool.getName().endsWith("Metaspace")) {
                return memoryPool;
            }
        }
        return null;
    }

    private MemoryPoolMXBean getOldGenMemoryPool() {
        for (final MemoryPoolMXBean memoryPool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (memoryPool.getName().endsWith("Old Gen")) {
                return memoryPool;
            }
        }
        return null;
    }

    private MemoryPoolMXBean getPermGenMemoryPool() {
        for (final MemoryPoolMXBean memoryPool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (memoryPool.getName().endsWith("Perm Gen")) {
                return memoryPool;
            }
        }
        return null;
    }

    private MemoryPoolMXBean getSurvivorSpaceMemoryPool() {
        for (final MemoryPoolMXBean memoryPool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (memoryPool.getName().endsWith("Survivor Space")) {
                return memoryPool;
            }
        }
        return null;
    }

    public double getUsedCodeCachePercentage() {
        if (usedCodeCache > 0 && maxCodeCache > 0) {
            return 100d * usedCodeCache / maxCodeCache;
        }
        return 0d;
    }

    public long getUsedDirectBufferSize() {
        long directBufferSize = 0;
        try {
            ObjectName directPool = new ObjectName(DIRECT_BUFFER_MBEAN);
            directBufferSize = (Long) mbeanServer.getAttribute(directPool, "MemoryUsed");
        } catch (Exception e) {
            CatLogger.getInstance().warn("MemoryInformation.getUsedDirectBufferSize failed.", e);
        }
        return directBufferSize;
    }

    public double getUsedEdenSpacePercentage() {
        if (usedEdenSpace > 0 && maxEdenSpace > 0) {
            return 100d * usedEdenSpace / maxEdenSpace;
        }
        return 0d;
    }

    public long getUsedMappedSize() {
        long mappedBufferSize = 0;
        try {
            ObjectName directPool = new ObjectName(MAPPED_BUFFER_MBEAN);
            mappedBufferSize = (Long) mbeanServer.getAttribute(directPool, "MemoryUsed");
        } catch (Exception e) {
            CatLogger.getInstance().warn("MemoryInformation.getUsedMappedSize failed.", e);
        }
        return mappedBufferSize;
    }

    public double getUsedMemoryPercentage() {
        return 100d * usedMemory / maxMemory;
    }

    public double getUsedMetaSpacePercentage() {
        if (usedMetaSpace > 0 && maxMetaSpace > 0) {
            return 100d * usedMetaSpace / maxMetaSpace;
        }
        return 0d;
    }

    public double getUsedNonHeapPercentage() {
        if (usedNonHeapMemory > 0 && maxNonHeapMemory > 0) {
            return 100d * usedNonHeapMemory / maxNonHeapMemory;
        }
        return 0d;
    }

    public double getUsedOldGenPercentage() {
        if (usedOldGen > 0 && maxOldGen > 0) {
            return 100d * usedOldGen / maxOldGen;
        }
        return 0d;
    }

    public double getUsedPermGenPercentage() {
        if (usedPermGen > 0 && maxPermGen > 0) {
            return 100d * usedPermGen / maxPermGen;
        }
        return 0d;
    }

    public double getUsedSurvivorSpacePercentage() {
        if (usedSurvivorSpace > 0 && maxSurvivorSpace > 0) {
            return 100d * usedSurvivorSpace / maxSurvivorSpace;
        }
        return 0d;
    }

    @Override
    public String toString() {
        return getClass().getSimpleName() + "[usedMemory=" + getUsedMemory() + ", maxMemroy=" + getMaxMemory() + ']';
    }

}
