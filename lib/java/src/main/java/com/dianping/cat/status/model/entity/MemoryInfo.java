package com.dianping.cat.status.model.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import java.util.ArrayList;
import java.util.List;

@Data
@EqualsAndHashCode(callSuper = true)
public class MemoryInfo extends BaseEntity<MemoryInfo> {
    @Setter
    @Accessors(chain = true)
    private long max;
    @Setter
    @Accessors(chain = true)
    private long total;
    @Setter
    @Accessors(chain = true)
    private long free;
    @Setter
    @Accessors(chain = true)
    private long heapUsage;
    @Setter
    @Accessors(chain = true)
    private long nonHeapUsage;
    private List<GcInfo> gcs = new ArrayList<GcInfo>();

    public MemoryInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitMemory(this);
    }

    public MemoryInfo addGc(GcInfo gc) {
        gcs.add(gc);
        return this;
    }

    @Override
    public void mergeAttributes(MemoryInfo other) {
        max = other.getMax();

        total = other.getTotal();

        free = other.getFree();

        heapUsage = other.getHeapUsage();

        nonHeapUsage = other.getNonHeapUsage();
    }

}
