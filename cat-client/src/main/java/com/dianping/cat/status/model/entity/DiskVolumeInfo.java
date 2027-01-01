package com.dianping.cat.status.model.entity;

import static com.dianping.cat.status.model.Constants.ATTR_ID;
import static com.dianping.cat.status.model.Constants.ENTITY_DISK_VOLUME;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class DiskVolumeInfo extends BaseEntity<DiskVolumeInfo> {
   @Setter
   private String m_id;

   @Setter
   private long m_total;

   @Setter
   private long m_free;

   @Setter
   private long m_usable;

   public DiskVolumeInfo() {
   }

   public DiskVolumeInfo(String id) {
      m_id = id;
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
      return m_free;
   }

   public String getId() {
      return m_id;
   }

   public long getTotal() {
      return m_total;
   }

   public long getUsable() {
      return m_usable;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(DiskVolumeInfo other) {
      assertAttributeEquals(other, ENTITY_DISK_VOLUME, ATTR_ID, m_id, other.getId());

      m_total = other.getTotal();

      m_free = other.getFree();

      m_usable = other.getUsable();
   }

}
