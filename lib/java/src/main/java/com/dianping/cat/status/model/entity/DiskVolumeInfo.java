package com.dianping.cat.status.model.entity;


import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import static com.dianping.cat.status.model.Constants.ATTR_ID;
import static com.dianping.cat.status.model.Constants.ENTITY_DISK_VOLUME;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class DiskVolumeInfo extends BaseEntity<DiskVolumeInfo> {
    @Getter
    @Setter
    @Accessors(chain = true)
    private String id;
    @Getter
    @Setter
    @Accessors(chain = true)
    private long total;
    @Getter
    @Setter
    @Accessors(chain = true)
    private long free;
    @Getter
    @Setter
    @Accessors(chain = true)
    private long usable;

    public DiskVolumeInfo() {
    }

    public DiskVolumeInfo(String id) {
        this.id = id;
    }

    @Override
    public void accept(IVisitor visitor) {
        visitor.visitDiskVolume(this);
    }

    @Override
    public boolean equals(Object obj) {
        if (obj instanceof DiskVolumeInfo) {
            DiskVolumeInfo _o = (DiskVolumeInfo) obj;
            String id = _o.getId();

            return this.id == id || this.id != null && this.id.equals(id);
        }

        return false;
    }

    @Override
    public int hashCode() {
        int hash = 0;

        hash = hash * 31 + (id == null ? 0 : id.hashCode());

        return hash;
    }

    @Override
    public void mergeAttributes(DiskVolumeInfo other) {
        assertAttributeEquals(other, ENTITY_DISK_VOLUME, ATTR_ID, id, other.getId());

        total = other.getTotal();

        free = other.getFree();

        usable = other.getUsable();
    }

}
