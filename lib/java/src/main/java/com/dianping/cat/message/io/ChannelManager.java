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
package com.dianping.cat.message.io;

import com.dianping.cat.Cat;
import com.dianping.cat.configuration.ApplicationEnvironment;
import com.dianping.cat.configuration.ClientConfigService;
import com.dianping.cat.configuration.DefaultClientConfigService;
import com.dianping.cat.configuration.client.entity.Server;
import com.dianping.cat.log.CatLogger;
import com.dianping.cat.message.internal.MessageIdFactory;
import com.dianping.cat.util.StringUtils;
import com.dianping.cat.util.Threads;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.*;
import io.netty.channel.nio.NioIoHandler;
import io.netty.channel.socket.nio.NioSocketChannel;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

public class ChannelManager implements Threads.Task {
    private ClientConfigService configService = DefaultClientConfigService.getInstance();
    private Bootstrap bootstrap;
    private volatile boolean active = true;
    private int channelStalledTimes = 0;
    private volatile ChannelHolder activeChannelHolder;
    private MessageIdFactory idFactory = MessageIdFactory.getInstance();
    private AtomicInteger attempts = new AtomicInteger();
    private int reconnectCount;
    private static final CatLogger LOGGER = CatLogger.getInstance();
    private static ChannelManager instance = new ChannelManager();

    public static ChannelManager getInstance() {
        return instance;
    }

    private ChannelManager() {
        EventLoopGroup group = new MultiThreadIoEventLoopGroup(1,
                Thread.ofPlatform().name("cat-netty-io-", 0).daemon().factory(), NioIoHandler.newFactory());

        Bootstrap bootstrap = new Bootstrap();
        bootstrap.group(group).channel(NioSocketChannel.class);
        bootstrap.option(ChannelOption.SO_KEEPALIVE, true);
        bootstrap.handler(new ChannelInitializer<Channel>() {
            @Override
            protected void initChannel(Channel ch) {
            }
        });
        this.bootstrap = bootstrap;
        activeChannelHolder = new ChannelHolder().setServerAddresses(List.of());
    }

    public ChannelFuture channel() {
        if (activeChannelHolder != null) {
            ChannelFuture future = activeChannelHolder.getActiveFuture();

            if (checkWritable(future)) {
                return future;
            }
        }
        return null;
    }

    private boolean checkActive(ChannelFuture future) {
        boolean isActive = false;

        if (future != null) {
            Channel channel = future.channel();

            if (channel.isActive() && channel.isOpen()) {
                isActive = true;
            } else {
                LOGGER.error("Channel buffer is not active, currentChannel={}.", future.channel().remoteAddress());
            }
        }

        return isActive;
    }

    private void checkServerChanged() {
        String routers = configService.getRouters();
        if (StringUtils.isEmpty(routers)) {
            configService.refreshConfig();
            routers = configService.getRouters();
        }
        ChannelHolder previous = activeChannelHolder;
        if (routers != null && routers.equals(previous.getActiveServerConfig())) {
            return;
        }
        List<InetSocketAddress> addresses = StringUtils.isEmpty(routers)
                ? configuredAddresses() : parseSocketAddress(routers);
        if (addresses.isEmpty() || addresses.equals(previous.getServerAddresses())) {
            return;
        }

        ChannelHolder next = initChannel(addresses, routers);
        if (next != null) {
            activeChannelHolder = next;
            if (next.isConnectChanged()) {
                closeChannel(previous.getActiveFuture());
                LOGGER.info("Switch active channel to {}.", next);
            }
        } else if (previous.getActiveFuture() == null) {
            // Keep retrying these endpoints even if TCP was still down at discovery time.
            activeChannelHolder = new ChannelHolder().setServerAddresses(addresses).setActiveServerConfig(routers);
        }
    }

    private List<InetSocketAddress> configuredAddresses() {
        List<InetSocketAddress> addresses = new ArrayList<>();
        for (Server server : configService.getServers()) {
            if (server.isEnabled()) {
                addresses.add(new InetSocketAddress(server.getIp(), server.getPort()));
            }
        }
        return addresses;
    }

    private boolean checkWritable(ChannelFuture future) {
        boolean isWritable = false;

        if (future != null) {
            Channel channel = future.channel();

            if (channel.isActive() && channel.isOpen()) {
                if (channel.isWritable()) {
                    isWritable = true;
                } else {
                    channel.flush();
                }
            } else {
                int count = attempts.incrementAndGet();

                if (count % 1000 == 0 || count == 1) {
                    LOGGER.error("Channel buffer is closed when sending message, attempts={}.", count);
                }
            }
        }

        return isWritable;
    }

    private void closeChannel(ChannelFuture channel) {
        try {
            if (channel != null) {
                SocketAddress address = channel.channel().remoteAddress();

                if (address != null) {
                    LOGGER.info("Close channel {}.", address);
                }
                channel.channel().close();
            }
        } catch (Exception e) {
            LOGGER.warn("ChannelManager.closeChannel failed.", e);
        }
    }


    private ChannelFuture createChannel(InetSocketAddress address) {
        LOGGER.info("Start connecting to CAT server {}.", address);
        ChannelFuture future = null;

        try {
            future = bootstrap.connect(address);
            future.awaitUninterruptibly(configService.getClientConnectTimeout(), TimeUnit.MILLISECONDS);
            if (!active) {
                closeChannel(future);
            } else if (!future.isSuccess()) {
                LOGGER.error("Unable to connect to CAT server {}.", address);
                closeChannel(future);
            } else {
                LOGGER.info("Connected to CAT server at {}.", address);
                return future;
            }
        } catch (Throwable e) {
            LOGGER.error("Unable to connect to CAT server {}.", address, e);

            if (future != null) {
                closeChannel(future);
            }
        }
        return null;
    }

    private void doubleCheckActiveServer(ChannelHolder channelHolder) {
        try {
            if (isChannelStalled(channelHolder)) {
                closeChannel(channelHolder.getActiveFuture());
                channelHolder.setActiveFuture(null).setActiveIndex(-1);
            }
        } catch (Throwable e) {
            LOGGER.error("Unable to check active CAT server channel.", e);
        }
    }

    @Override
    public String getName() {
        return "netty-channel-health-check";
    }

    private ChannelHolder initChannel(List<InetSocketAddress> addresses, String serverConfig) {
        try {
            int len = addresses.size();

            for (int i = 0; active && i < len; i++) {
                InetSocketAddress address = addresses.get(i);
                String hostAddress = address.isUnresolved() ? address.getHostString() : address.getAddress().getHostAddress();
                ChannelHolder holder = null;

                if (activeChannelHolder != null && activeChannelHolder.getActiveFuture() != null
                        && address.equals(activeChannelHolder.getActiveFuture().channel().remoteAddress())
                        && checkActive(activeChannelHolder.getActiveFuture())) {
                    holder = new ChannelHolder();
                    holder.setActiveFuture(activeChannelHolder.getActiveFuture()).setConnectChanged(false);
                } else {
                    ChannelFuture future = createChannel(address);

                    if (future != null) {
                        holder = new ChannelHolder();
                        holder.setActiveFuture(future).setConnectChanged(true);
                    }
                }
                if (holder != null) {
                    holder.setActiveIndex(i).setIp(hostAddress);
                    holder.setActiveServerConfig(serverConfig).setServerAddresses(addresses);

                    LOGGER.info("Initialized CAT server channel, activeHolder={}.", holder);
                    return holder;
                }
            }
        } catch (Exception e) {
            LOGGER.error("Unable to initialize CAT server channel, serverConfig={}.", serverConfig, e);
        }

        try {
            StringBuilder sb = new StringBuilder();

            for (InetSocketAddress address : addresses) {
                sb.append(address.toString()).append(";");
            }
            LOGGER.info("Unable to initialize CAT server, addresses={}.", sb);
        } catch (Exception e) {
            LOGGER.warn("ChannelManager.initChannel failed.", e);
        }
        return null;
    }

    private boolean isChannelStalled(ChannelHolder holder) {
        ChannelFuture future = holder.getActiveFuture();
        boolean active = checkActive(future);

        if (!active) {
            return (++channelStalledTimes) % 3 == 0;
        } else {
            if (channelStalledTimes > 0) {
                channelStalledTimes--;
            }
            return false;
        }
    }

    private List<InetSocketAddress> parseSocketAddress(String content) {
        return ApplicationEnvironment.parseRouters(content).stream()
                .map(uri -> new InetSocketAddress(uri.getHost(), uri.getPort()))
                .toList();
    }

    private void reconnectDefaultServer(ChannelFuture activeFuture, List<InetSocketAddress> serverAddresses) {
        try {
            int reconnectServers = activeChannelHolder.getActiveIndex();

            if (reconnectServers == -1) {
                reconnectServers = serverAddresses.size();
            }
            for (int i = 0; active && i < reconnectServers; i++) {
                InetSocketAddress address = serverAddresses.get(i);
                ChannelFuture future = createChannel(address);

                if (future != null) {
                    activeChannelHolder.setActiveIndex(i);
                    activeChannelHolder.setIp(address.isUnresolved() ? address.getHostString() : address.getAddress().getHostAddress());
                    activeChannelHolder.setActiveFuture(future);
                    closeChannel(activeFuture);
                    break;
                }
            }
        } catch (Throwable e) {
            LOGGER.error("Unable to reconnect default CAT server, serverAddresses={}.", serverAddresses, e);
        }
    }


    @Override
    public void run() {
        try {
            monitorConnections();
        } finally {
            closeChannel(activeChannelHolder.getActiveFuture());
            activeChannelHolder.setActiveFuture(null);
            bootstrap.config().group().shutdownGracefully(0, 2, TimeUnit.SECONDS).awaitUninterruptibly();
        }
    }

    private void monitorConnections() {
        while (active) {
            if (Cat.isEnabled()) {
                if (reconnectCount % 10 == 0) {
                    try {
                        checkServerChanged();
                    } catch (Exception e) {
                        LOGGER.error("Unable to refresh CAT endpoints", e);
                    }
                }
                if (++reconnectCount % 10 == 0) {
                    idFactory.saveMark();
                }

                doubleCheckActiveServer(activeChannelHolder);
                reconnectDefaultServer(activeChannelHolder.getActiveFuture(), activeChannelHolder.getServerAddresses());
            }

            try {
                Thread.sleep(1000L);
            } catch (InterruptedException e) {
                LOGGER.warn("ChannelManager.monitorConnections interrupted.", e);
                return;
            }
        }
    }

    @Override
    public void shutdown() {
        active = false;
    }

    public class ChannelHolder {
        private volatile ChannelFuture activeFuture;
        private int activeIndex = -1;
        private String activeServerConfig;
        private List<InetSocketAddress> serverAddresses;
        private String ip;
        private boolean connectChanged;

        public ChannelFuture getActiveFuture() {
            return activeFuture;
        }

        public int getActiveIndex() {
            return activeIndex;
        }

        public String getActiveServerConfig() {
            return activeServerConfig;
        }

        public String getIp() {
            return ip;
        }

        public List<InetSocketAddress> getServerAddresses() {
            return serverAddresses;
        }

        public boolean isConnectChanged() {
            return connectChanged;
        }

        public ChannelHolder setActiveFuture(ChannelFuture activeFuture) {
            this.activeFuture = activeFuture;
            return this;
        }

        public ChannelHolder setActiveIndex(int activeIndex) {
            this.activeIndex = activeIndex;
            return this;
        }

        public ChannelHolder setActiveServerConfig(String activeServerConfig) {
            this.activeServerConfig = activeServerConfig;
            return this;
        }

        public ChannelHolder setConnectChanged(boolean connectChanged) {
            this.connectChanged = connectChanged;
            return this;
        }

        public ChannelHolder setIp(String ip) {
            this.ip = ip;
            return this;
        }

        public ChannelHolder setServerAddresses(List<InetSocketAddress> serverAddresses) {
            this.serverAddresses = serverAddresses;
            return this;
        }

        public String toString() {
            StringBuilder sb = new StringBuilder();

            sb.append("active future :").append(activeFuture.channel().remoteAddress());
            sb.append(" index:").append(activeIndex);
            sb.append(" ip:").append(ip);
            sb.append(" server config:").append(activeServerConfig);
            return sb.toString();
        }
    }

}
