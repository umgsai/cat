package com.dianping.cat.status.model.entity;


import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

@Data
@EqualsAndHashCode(callSuper = true)
public class RuntimeInfo extends BaseEntity<RuntimeInfo> {
    @Setter
    @Accessors(chain = true)
    private long startTime;
    @Setter
    @Accessors(chain = true)
    private long upTime;
    @Setter
    @Accessors(chain = true)
    private String javaVersion;
    @Setter
    @Accessors(chain = true)
    private String userName;
    @Setter
    @Accessors(chain = true)
    private String userDir;
    @Setter
    @Accessors(chain = true)
    private String javaClasspath;

    public RuntimeInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitRuntime(this);
    }

    @Override
    public void mergeAttributes(RuntimeInfo other) {
        startTime = other.getStartTime();

        upTime = other.getUpTime();

        if (other.getJavaVersion() != null) {
            javaVersion = other.getJavaVersion();
        }

        if (other.getJavaClasspath() != null) {
            javaClasspath = other.getJavaClasspath();
        }

        if (other.getUserDir() != null) {
            userDir = other.getUserDir();
        }

        if (other.getUserName() != null) {
            userName = other.getUserName();
        }
    }

}
