package com.dianping.cat.status.model.entity;

import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.Setter;
import lombok.experimental.Accessors;
import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

@Data
@EqualsAndHashCode(callSuper = true)
public class MessageInfo extends BaseEntity<MessageInfo> {
    @Setter
    @Accessors(chain = true)
    private long produced;
    @Setter
    @Accessors(chain = true)
    private long overflowed;
    @Setter
    @Accessors(chain = true)
    private long bytes;

    public MessageInfo() {
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitMessage(this);
    }

    @Override
    public void mergeAttributes(MessageInfo other) {
        produced = other.getProduced();

        overflowed = other.getOverflowed();

        bytes = other.getBytes();
    }

}
