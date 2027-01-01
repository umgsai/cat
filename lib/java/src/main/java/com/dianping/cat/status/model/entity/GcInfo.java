package com.dianping.cat.status.model.entity;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

@Data
@EqualsAndHashCode(callSuper = true)
public class GcInfo extends BaseEntity<GcInfo> {
    @Setter
    @Accessors(chain = true)
    private String name;
    @Setter
    @Accessors(chain = true)
    private long count;
    @Setter
    @Accessors(chain = true)
    private long time;

    public GcInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitGc(this);
    }

    @Override
    public void mergeAttributes(GcInfo other) {
        if (other.getName() != null) {
            name = other.getName();
        }

        count = other.getCount();

        time = other.getTime();
    }

}
