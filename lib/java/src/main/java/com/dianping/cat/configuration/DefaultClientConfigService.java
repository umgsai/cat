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
package com.dianping.cat.configuration;

import com.dianping.cat.log.CatLogger;
import com.dianping.cat.util.NetworkHelper;
import com.dianping.cat.util.Properties;
import com.dianping.cat.util.Splitters;
import com.dianping.cat.util.StringUtils;
import com.dianping.cat.Cat;
import com.dianping.cat.analyzer.MetricTagAggregator;
import com.dianping.cat.configuration.client.entity.ClientConfig;
import com.dianping.cat.configuration.client.entity.Server;
import com.dianping.cat.configuration.property.entity.Property;
import com.dianping.cat.configuration.property.entity.PropertyConfig;
import com.dianping.cat.message.spi.MessageTree;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class DefaultClientConfigService implements ClientConfigService {
    private volatile ClientConfig config;
    private volatile String routers;
    private volatile double samplingRate = 1d;
    private volatile boolean block = false;
    private volatile Runnable discardPendingMessages = () -> { };
    private volatile int timeout = 1000;
    private MessageTreeTypeParser treeParser = new MessageTreeTypeParser();
    private Map<String, List<Integer>> longConfigs = new LinkedHashMap<String, List<Integer>>();
    private static final CatLogger LOGGER = CatLogger.getInstance();
    private static DefaultClientConfigService instance = new DefaultClientConfigService();

    public static DefaultClientConfigService getInstance() {
        return instance;
    }

    private DefaultClientConfigService() {
        String config = System.getProperty(Cat.CLIENT_CONFIG);

        if (StringUtils.isNotEmpty(config)) {
            try {
                this.config = ApplicationEnvironment.parseClientConfig(config);
                LOGGER.info("Setup CAT with config: " + config);
            } catch (Exception e) {
                LOGGER.error("Invalid CAT client config: " + config, e);
            }
        }

        if (this.config == null) {
            String appName = ApplicationEnvironment.loadAppName(Cat.UNKNOWN);
            this.config = ApplicationEnvironment.loadStartupConfig(appName);
            LOGGER.info("Setup CAT with default configuration: " + this.config);
        }
    }

    @Override
    public int getClientConnectTimeout() {
        return timeout;
    }

    @Override
    public String getDomain() {
        return config.getDomain();
    }

    @Override
    public int getLongConfigThreshold(String key) {
        List<Integer> values = longConfigs.get(key);
        int value;

        if (values != null && !values.isEmpty()) {
            value = values.get(0);
        } else {
            value = ProblemLongType.findByName(key).getThreshold();
        }

        return value;
    }

    @Override
    public int getLongThresholdByDuration(String key, int duration) {
        List<Integer> values = longConfigs.get(key);

        if (values != null) {
            for (int i = values.size() - 1; i >= 0; i--) {
                int userThreshold = values.get(i);

                if (duration >= userThreshold) {
                    return userThreshold;
                }
            }
        }

        return -1;
    }

    @Override
    public String getRouters() {
        return routers;
    }

    public double getSamplingRate() {
        return samplingRate;
    }

    private String getServerConfigUrl(ClientConfig config, int index) {
        List<Server> servers = config.getServers();
        int size = servers.size();
        Server server = servers.get(index % size);
        int httpPort = server.getHttpPort();
        String serverIp = server.getIp();

        String hostname = NetworkInterfaceManager.INSTANCE.getLocalHostName();
        String ip = NetworkInterfaceManager.INSTANCE.getLocalHostAddress();

        hostname = URLEncoder.encode(hostname, StandardCharsets.UTF_8);

        return String.format("http://%s:%d/cat/mvc/s/router?domain=%s&ip=%s&op=properties&env=%s&hostname=%s", serverIp.trim(),
                httpPort, getDomain(), ip, ApplicationEnvironment.ENVIRONMENT, hostname);
    }

    @Override
    public List<Server> getServers() {
        return config.getServers();
    }

    private boolean isDevMode() {
        String devMode = Properties.forString().fromEnv().fromSystem().getProperty("devMode", "false");

        return "true".equals(devMode);
    }

    public void onMessageBlock(Runnable discardPendingMessages) {
        this.discardPendingMessages = discardPendingMessages;
    }

    public boolean isMessageBlock() {
        return block;
    }

    @Override
    public MessageType parseMessageType(MessageTree tree) {
        if (!tree.canDiscard()) {
            return MessageType.NORMAL_MESSAGE;
        } else {
            return treeParser.parseMessageType(tree);
        }
    }

    public synchronized void refreshConfig() {
        boolean recovering = config.getServers().isEmpty();
        if (recovering) {
            config = ApplicationEnvironment.loadClientConfig(getDomain());
            if (config.getServers().isEmpty()) {
                return;
            }
        }

        int start = (int) (Math.random() * 10);
        int attempts = Math.min(3, config.getServers().size());
        for (int retry = 0; retry < attempts; retry++) {
            if (Thread.currentThread().isInterrupted()) {
                return;
            }
            String url = getServerConfigUrl(config, start + retry);
            try {
                refreshConfig(url);
                LOGGER.info("Connected to CAT server config url, retry={}, url={}.", retry, url);
                return;
            } catch (Exception e) {
                LOGGER.error("Unable to connect to CAT server config url, retry={}, url={}.", retry + 1, url, e);
            }
        }

        if (!recovering && !isDevMode() && !Thread.currentThread().isInterrupted()) {
            try {
                ClientConfig remote = ApplicationEnvironment.parseClientConfig(ApplicationEnvironment.loadRemoteClientConfig());
                if (!remote.getServers().isEmpty()) {
                    refreshConfig(getServerConfigUrl(remote, start));
                }
            } catch (Exception e) {
                LOGGER.error("Unable to connect to CAT server config url from remote config.", e);
            }
        }
    }

    @Override
    public synchronized void refreshConfig(PropertyConfig routerConfig) {
        refreshRouting(routerConfig);
        refreshInnerConfig(routerConfig);
    }

    private void refreshConfig(String url) throws Exception {
        String content = NetworkHelper.readFromUrlWithRetry(url);
        PropertyConfig routerConfig = parseConfig(content.trim());

        if (refreshRouting(routerConfig)) {
            storeServersByUrl(url);
        }
        refreshInnerConfig(routerConfig);
    }

    static PropertyConfig parseConfig(String content) {
        if (!content.startsWith("{") || !content.endsWith("}")) {
            throw new IllegalArgumentException("Invalid CAT router config: " + content);
        }

        PropertyConfig config = new PropertyConfig();
        String keyValuePairs = content.substring(1, content.length() - 1);
        List<String> items = Splitters.by(',').trim().noEmptyItem().split(keyValuePairs);

        for (String item : items) {
            int index = item.indexOf('=');

            if (index <= 0) {
                throw new IllegalArgumentException("Invalid CAT router property: " + item);
            }

            String key = item.substring(0, index).trim();
            String value = item.substring(index + 1).trim();

            config.addProperty(new Property(key).setValue(value));
        }

        return config;
    }

    private boolean refreshRouting(PropertyConfig routerConfig) {
        // Apply a stop order before publishing or caching the endpoints from the same response.
        Property blocks = routerConfig.findProperty("block");
        if (blocks != null) {
            boolean wasBlocked = block;
            block = Boolean.parseBoolean(blocks.getValue());
            if (block) {
                Cat.disable();
                if (!wasBlocked) {
                    discardPendingMessages.run();
                }
            } else {
                Cat.enable();
            }
        }
        return refreshRouters(routerConfig);
    }

    private void refreshInnerConfig(PropertyConfig routerConfig) {
        Property sample = routerConfig.findProperty("sample");
        if (null != sample) {
            samplingRate = Double.parseDouble(sample.getValue());
            if (samplingRate <= 0) {
                samplingRate = 0;
            }
        }

        Property multiInstance = routerConfig.findProperty("multiInstances");
        if (null != multiInstance) {
            boolean multiInstances = Boolean.parseBoolean(multiInstance.getValue());
            if (multiInstances) {
                Cat.enableMultiInstances();
            } else {
                Cat.disableMultiInstances();
            }
        }

        Property startTransactionTypes = routerConfig.findProperty("startTransactionTypes");
        Property matchTransactionTypes = routerConfig.findProperty("matchTransactionTypes");
        if (null != startTransactionTypes && null != matchTransactionTypes) {
            String startTypes = startTransactionTypes.getValue();
            String matchTypes = matchTransactionTypes.getValue();
            for (ProblemLongType longType : ProblemLongType.values()) {
                final String name = longType.getName();
                String propertyName = name + "s";
                Property property = routerConfig.findProperty(propertyName);

                if (property != null) {
                    String values = property.getValue();

                    if (values != null) {
                        List<String> valueStrs = Splitters.by(',').trim().split(values);
                        List<Integer> thresholds = new LinkedList<Integer>();

                        for (String valueStr : valueStrs) {
                            try {
                                thresholds.add(Integer.parseInt(valueStr));
                            } catch (Exception e) {
                                LOGGER.warn("DefaultClientConfigService.refreshInnerConfig failed.", e);
                            }
                        }
                        if (!thresholds.isEmpty()) {
                            longConfigs.put(name, thresholds);
                        }
                    }
                }
            }
            treeParser.refresh(startTypes, matchTypes);
        }

        Property maxMetricProperty = routerConfig.findProperty("maxMetricTagValues");
        if (maxMetricProperty != null) {
            int maxMetricTagValues = Integer.parseInt(maxMetricProperty.getValue());

            if (maxMetricTagValues != MetricTagAggregator.MAX_KEY_SIZE) {
                MetricTagAggregator.MAX_KEY_SIZE = maxMetricTagValues;
            }
        }

        Property timeout = routerConfig.findProperty("clientConnectTimeout");
        if (timeout != null) {
            this.timeout = Integer.parseInt(timeout.getValue());
        }
    }

    private boolean refreshRouters(PropertyConfig routerConfig) {
        Property property = routerConfig.findProperty("routers");
        if (property == null || StringUtils.isEmpty(property.getValue())) {
            return false;
        }
        String value = property.getValue();
        List<URI> addresses = ApplicationEnvironment.parseRouters(value);
        if (addresses.isEmpty()) {
            LOGGER.warn("Ignoring CAT router update without valid endpoints");
            return false;
        }
        String valid = addresses.stream().map(URI::getRawAuthority).collect(Collectors.joining(";"));
        String newRouters = value.endsWith(";") ? valid + ";" : valid;
        if (newRouters.equals(routers)) {
            return false;
        }
        routers = newRouters;
        return true;
    }

    public void setSample(double sample) {
        samplingRate = sample;
    }

    private void storeServersByUrl(String url) {
        try {
            int httpPort = URI.create(url).getPort();
            ApplicationEnvironment.storeServers(routers, httpPort);
        } catch (Exception e) {
            LOGGER.warn("DefaultClientConfigService.storeServersByUrl failed.", e);
        }
    }

}
