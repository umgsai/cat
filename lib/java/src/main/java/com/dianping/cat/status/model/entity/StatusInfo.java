package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.transform.DefaultXmlBuilder;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import java.util.Date;
import java.util.LinkedHashMap;
import java.util.Map;

@Data
@EqualsAndHashCode(callSuper = true)
public class StatusInfo extends BaseEntity<StatusInfo> {
    @Setter
    @Accessors(chain = true)
    private Date timestamp;
    @Setter
    @Accessors(chain = true)
    private RuntimeInfo runtime;
    @Setter
    @Accessors(chain = true)
    private OsInfo os;
    @Setter
    @Accessors(chain = true)
    private DiskInfo disk;
    @Setter
    @Accessors(chain = true)
    private MemoryInfo memory;
    @Setter
    @Accessors(chain = true)
    private ThreadsInfo thread;
    @Setter
    @Accessors(chain = true)
    private MessageInfo message;
    private final Map<String, Extension> extensions = new LinkedHashMap<String, Extension>();

    public StatusInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitStatus(this);
    }

    public StatusInfo addExtension(Extension extension) {
        extensions.put(extension.getId(), extension);
        return this;
    }

    public Extension findExtension(String id) {
        return extensions.get(id);
    }

    public Extension findOrCreateExtension(String id) {
        Extension extension = extensions.get(id);

        if (extension == null) {
            synchronized (extensions) {
                extension = extensions.get(id);

                if (extension == null) {
                    extension = new Extension(id);
                    extensions.put(id, extension);
                }
            }
        }

        return extension;
    }

    @Override
    public void mergeAttributes(StatusInfo other) {
        if (other.getTimestamp() != null) {
            timestamp = other.getTimestamp();
        }
    }

    public boolean removeExtension(String id) {
        if (extensions.containsKey(id)) {
            extensions.remove(id);
            return true;
        }

        return false;
    }

    @Override
    public String toString() {
        return new DefaultXmlBuilder().buildXml(this);
    }
}
