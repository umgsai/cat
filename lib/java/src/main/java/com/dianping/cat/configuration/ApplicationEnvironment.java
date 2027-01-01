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
import com.dianping.cat.util.Files;
import com.dianping.cat.util.NetworkHelper;
import com.dianping.cat.util.Splitters;
import com.dianping.cat.util.StringUtils;
import com.dianping.cat.Cat;
import com.dianping.cat.configuration.client.entity.ClientConfig;
import com.dianping.cat.configuration.client.entity.Server;
import com.dianping.cat.configuration.client.transform.DefaultSaxParser;
import org.xml.sax.SAXException;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

public class ApplicationEnvironment {
    private static final String HOST = "org.cat";
    private static final String PROPERTIES_FILE = "/META-INF/app.properties";
    private static final String CACHE_FILE = "client_cache.xml";
    private static final String CLIENT_FILE = "client.xml";
    public static final String ENVIRONMENT;
    public static final String CELL;
    public static final String VERSION = loadClientVersion();

    private static String loadClientVersion() {
        // A repackaged application can replace the JAR manifest with its own version.
        try (InputStream input = ApplicationEnvironment.class.getResourceAsStream("client-version.properties")) {
            if (input != null) {
                Properties properties = new Properties();
                properties.load(input);
                String version = properties.getProperty("version");
                if (version != null && !version.isBlank() && !version.startsWith("@")) {
                    return version;
                }
            }
        } catch (IOException failure) {
            // IDE classpaths may lack the filtered resource.
            CatLogger.getInstance().warn("ApplicationEnvironment.loadClientVersion failed.", failure);
        }
        return Cat.UNKNOWN;
    }

    static {
        String env;
        String cell;

        try {
            String file = "/data/webapps/appenv";
            Properties pro = new Properties();

            pro.load(new FileInputStream(new File(file)));
            env = pro.getProperty("env");

            if (StringUtils.isEmpty(env)) {
                env = pro.getProperty("deployenv");
            }

            cell = pro.getProperty("cell");
        } catch (Exception e) {
            CatLogger.getInstance().warn("Failed to initialize ApplicationEnvironment.", e);
            env = Cat.UNKNOWN;
            cell = "";
        }

        if (env == null) {
            env = Cat.UNKNOWN;
        }

        if (cell == null) {
            cell = "";
        }

        ENVIRONMENT = env.trim();
        CELL = cell.trim();
    }

    private static boolean isDevMode() {
        String devMode = com.dianping.cat.util.Properties.forString().fromEnv().fromSystem().getProperty("devMode", "false");

        return "true".equals(devMode);
    }

    public static String loadAppName(String defaultDomain) {
        String appName = null;
        InputStream in = null;

        try {
            in = Thread.currentThread().getContextClassLoader().getResourceAsStream(PROPERTIES_FILE);

            if (in == null) {
                in = Cat.class.getResourceAsStream(PROPERTIES_FILE);
            }
            if (in != null) {
                Properties prop = new Properties();

                prop.load(in);

                appName = prop.getProperty("app.name");

                if (appName != null) {
                    return appName;
                }
            }
        } catch (Exception failure) {
            CatLogger.getInstance().warn("ApplicationEnvironment.loadAppName failed.", failure);
        } finally {
            if (in != null) {
                try {
                    in.close();
                } catch (Exception failure) {
                    CatLogger.getInstance().warn("Failed to close a resource in ApplicationEnvironment.", failure);
                }
            }
        }
        return defaultDomain;
    }

    public static ClientConfig loadStartupConfig(String domain) {
        ClientConfig local = loadLocalConfig(new File(Cat.getCatHome()), !isDevMode());
        return local == null ? new ClientConfig(domain) : local.setDomain(domain);
    }

    public static ClientConfig loadClientConfig(String domain) {
        ClientConfig config = loadStartupConfig(domain);
        if (config.getServers().isEmpty()) {
            try {
                return parseClientConfig(loadRemoteClientConfig()).setDomain(domain);
            } catch (Exception e) {
                CatLogger.getInstance().warn("CAT configuration unavailable, starting offline", e);
            }
        }
        return config;
    }

    static ClientConfig loadLocalConfig(File home, boolean useCache) {
        ClientConfig cached = useCache ? readConfig(new File(home, CACHE_FILE)) : null;
        return cached != null ? cached : readConfig(new File(home, CLIENT_FILE));
    }

    private static ClientConfig readConfig(File file) {
        try {
            if (file.isFile()) {
                ClientConfig config = parseClientConfig(Files.forIO().readFrom(file, "utf-8"));
                if (!config.getServers().isEmpty()) {
                    return config;
                }
                CatLogger.getInstance().warn("No usable CAT servers in {}", file);
            }
        } catch (Exception e) {
            CatLogger.getInstance().warn("Cannot load CAT configuration from " + file, e);
        }
        return null;
    }

    static ClientConfig parseClientConfig(String xml) throws IOException, SAXException {
        ClientConfig config = DefaultSaxParser.parse(xml);
        config.getServers().removeIf(server -> server.getIp() == null || server.getIp().isBlank()
                || server.getPort() <= 0 || server.getPort() > 65535);
        return config;
    }

    public static String loadRemoteClientConfig() throws Exception {
        String host = com.dianping.cat.util.Properties.forString().fromEnv().fromSystem().getProperty("CAT_HOST", HOST);
        String path = String.format("http://%s/cat/s/launch", host);
        String hostName = NetworkInterfaceManager.INSTANCE.getLocalHostName();

        hostName = URLEncoder.encode(hostName, StandardCharsets.UTF_8);

        String url = path + "?ip=" + NetworkInterfaceManager.INSTANCE.getLocalHostAddress() + "&env=" + ENVIRONMENT
                + "&hostname=" + hostName;

        return NetworkHelper.readFromUrlWithRetry(url);
    }

    public static List<URI> parseRouters(String routers) {
        List<URI> addresses = new ArrayList<>();
        for (String entry : Splitters.by(';').trim().noEmptyItem().split(routers)) {
            try {
                URI uri = URI.create("tcp://" + entry);
                if (entry.equals(uri.getRawAuthority()) && uri.getHost() != null && uri.getUserInfo() == null
                        && uri.getPort() > 0 && uri.getPort() <= 65535) {
                    addresses.add(uri);
                }
            } catch (IllegalArgumentException failure) {
                // A malformed entry must not hide the other servers in the same response.
                CatLogger.getInstance().warn("ApplicationEnvironment.parseRouters failed.", failure);
            }
        }
        return addresses;
    }

    public static void storeServers(String servers, int httpPort) {
        try {
            ClientConfig config = new ClientConfig();
            for (URI router : parseRouters(servers)) {
                config.addServer(new Server(router.getHost()).setHttpPort(httpPort).setPort(router.getPort()));
            }
            if (!config.getServers().isEmpty()) {
                config.setDomain(null);
                Files.forIO().writeTo(new File(Cat.getCatHome(), CACHE_FILE), config.toString());
            }
        } catch (Exception e) {
            CatLogger.getInstance().warn("Cannot cache CAT routers", e);
        }
    }

}
