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
public class Domain extends BaseEntity<Domain> {
    @Setter
    @Accessors(chain = true)
    private String id;
    @Setter
    @Accessors(chain = true)
    private String ip;
    @Setter
    @Accessors(chain = true)
    private boolean enabled = true;
    @Setter
    @Accessors(chain = true)
    private int maxMessageSize = 1000;

    public Domain() {
    }

    public Domain(String id) {
        this.id = id;
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitDomain(this);
    }

    @Override
    public void mergeAttributes(Domain other) {
        assertAttributeEquals(other, Constants.ENTITY_DOMAIN, Constants.ATTR_ID, id, other.getId());

        if (other.getIp() != null) {
            ip = other.getIp();
        }

        enabled = other.isEnabled();

        maxMessageSize = other.getMaxMessageSize();
    }

}
