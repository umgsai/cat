package com.dianping.cat.status.model.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

@Data
@EqualsAndHashCode(callSuper = true)
public class ThreadsInfo extends BaseEntity<ThreadsInfo> {
    @Setter
    @Accessors(chain = true)
    private int count;
    @Setter
    @Accessors(chain = true)
    private int daemonCount;
    @Setter
    @Accessors(chain = true)
    private int peekCount;
    @Setter
    @Accessors(chain = true)
    private int totalStartedCount;
    @Setter
    @Accessors(chain = true)
    private int catThreadCount;
    @Setter
    @Accessors(chain = true)
    private int pigeonThreadCount;
    @Setter
    @Accessors(chain = true)
    private int httpThreadCount;
    @Setter
    @Accessors(chain = true)
    private String dump;

    public ThreadsInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitThread(this);
    }

    @Override
    public void mergeAttributes(ThreadsInfo other) {
        count = other.getCount();

        daemonCount = other.getDaemonCount();

        peekCount = other.getPeekCount();

        totalStartedCount = other.getTotalStartedCount();

        catThreadCount = other.getCatThreadCount();

        pigeonThreadCount = other.getPigeonThreadCount();

        httpThreadCount = other.getHttpThreadCount();
    }

}
