package com.dianping.cat.configuration.client.entity;

import com.dianping.cat.configuration.client.BaseEntity;
import com.dianping.cat.configuration.client.Constants;
import com.dianping.cat.configuration.client.IVisitor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = true)
public class Server extends BaseEntity<Server> {
    @Setter
    @Accessors(chain = true)
    private String ip;
    @Setter
    @Accessors(chain = true)
    private int port = 2280;
    @Setter
    @Accessors(chain = true)
    private int httpPort = 8080;
    @Setter
    @Accessors(chain = true)
    private boolean enabled = true;

    public Server() {
    }

    public Server(String ip) {
        this.ip = ip;
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitServer(this);
    }

    @Override
    public void mergeAttributes(Server other) {
        assertAttributeEquals(other, Constants.ENTITY_SERVER, Constants.ATTR_IP, ip, other.getIp());

        port = other.getPort();

        httpPort = other.getHttpPort();

        enabled = other.isEnabled();
    }

}
