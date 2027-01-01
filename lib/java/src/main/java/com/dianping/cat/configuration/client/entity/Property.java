package com.dianping.cat.configuration.client.entity;

import com.dianping.cat.configuration.client.BaseEntity;
import com.dianping.cat.configuration.client.IVisitor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = true)
public class Property extends BaseEntity<Property> {
    @Setter
    @Accessors(chain = true)
    private String name;
    @Setter
    @Accessors(chain = true)
    private String text;

    public Property() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitProperty(this);
    }

    @Override
    public void mergeAttributes(Property other) {
        if (other.getName() != null) {
            name = other.getName();
        }
    }

}
