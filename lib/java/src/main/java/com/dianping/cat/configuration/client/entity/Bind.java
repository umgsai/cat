package com.dianping.cat.configuration.client.entity;

import com.dianping.cat.configuration.client.BaseEntity;
import com.dianping.cat.configuration.client.IVisitor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = true)
public class Bind extends BaseEntity<Bind> {
    @Setter
    @Accessors(chain = true)
    private String ip;
    @Setter
    @Accessors(chain = true)
    private int port;

    public Bind() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitBind(this);
    }

    @Override
    public void mergeAttributes(Bind other) {
        if (other.getIp() != null) {
            ip = other.getIp();
        }

        port = other.getPort();
    }

}
