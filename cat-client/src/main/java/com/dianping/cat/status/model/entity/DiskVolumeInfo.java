package com.dianping.cat.status.model.entity;

import static com.dianping.cat.status.model.Constants.ATTR_ID;
import static com.dianping.cat.status.model.Constants.ENTITY_DISK_VOLUME;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class DiskVolumeInfo extends BaseEntity<DiskVolumeInfo> {
   @Setter
   private String id;

   @Setter
   private long total;

   @Setter
   private long free;

   @Setter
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

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public long getFree() {
      return free;
   }

   public String getId() {
      return id;
   }

   public long getTotal() {
      return total;
   }

   public long getUsable() {
      return usable;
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
