package com.dianping.cat.configuration.property.entity;

import com.dianping.cat.configuration.property.BaseEntity;
import com.dianping.cat.configuration.property.Constants;
import com.dianping.cat.configuration.property.IVisitor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;

@Data
@EqualsAndHashCode(callSuper = true)
public class Property extends BaseEntity<Property> {
    @Setter
    @Accessors(chain = true)
    private String id;
    @Setter
    @Accessors(chain = true)
    private String value;

    public Property() {
    }

    public Property(String id) {
        this.id = id;
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitProperty(this);
    }

    @Override
    public void mergeAttributes(Property other) {
        assertAttributeEquals(other, Constants.ENTITY_PROPERTY, Constants.ATTR_ID, id, other.getId());

        if (other.getValue() != null) {
            value = other.getValue();
        }
    }

}
