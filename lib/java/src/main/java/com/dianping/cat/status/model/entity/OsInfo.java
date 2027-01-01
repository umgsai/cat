package com.dianping.cat.status.model.entity;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

@Data
@EqualsAndHashCode(callSuper = true)
public class OsInfo extends BaseEntity<OsInfo> {
    @Setter
    @Accessors(chain = true)
    private String name;
    @Setter
    @Accessors(chain = true)
    private String arch;
    @Setter
    @Accessors(chain = true)
    private String version;
    @Setter
    @Accessors(chain = true)
    private int availableProcessors;
    @Setter
    @Accessors(chain = true)
    private double systemLoadAverage;
    @Setter
    @Accessors(chain = true)
    private long processTime;
    @Setter
    @Accessors(chain = true)
    private long totalPhysicalMemory;
    @Setter
    @Accessors(chain = true)
    private long freePhysicalMemory;
    @Setter
    @Accessors(chain = true)
    private long committedVirtualMemory;
    @Setter
    @Accessors(chain = true)
    private long totalSwapSpace;
    @Setter
    @Accessors(chain = true)
    private long freeSwapSpace;

    public OsInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitOs(this);
    }

    @Override
    public void mergeAttributes(OsInfo other) {
        if (other.getName() != null) {
            name = other.getName();
        }

        if (other.getArch() != null) {
            arch = other.getArch();
        }

        if (other.getVersion() != null) {
            version = other.getVersion();
        }

        availableProcessors = other.getAvailableProcessors();

        systemLoadAverage = other.getSystemLoadAverage();

        processTime = other.getProcessTime();

        totalPhysicalMemory = other.getTotalPhysicalMemory();

        freePhysicalMemory = other.getFreePhysicalMemory();

        committedVirtualMemory = other.getCommittedVirtualMemory();

        totalSwapSpace = other.getTotalSwapSpace();

        freeSwapSpace = other.getFreeSwapSpace();
    }

}
