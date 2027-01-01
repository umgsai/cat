package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_PATH;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_DISK;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Disk extends BaseEntity<Disk> {
   @Setter
   private String m_path;

   @Setter
   private long m_total;

   @Setter
   private long m_free;

   @Setter
   private long m_usable;

   public Disk() {
   }

   public Disk(String path) {
      m_path = path;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDisk(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Disk) {
         Disk _o = (Disk) obj;

         if (!equals(getPath(), _o.getPath())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public long getFree() {
      return m_free;
   }

   public String getPath() {
      return m_path;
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

      hash = hash * 31 + (m_path == null ? 0 : m_path.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Disk other) {
      assertAttributeEquals(other, ENTITY_DISK, ATTR_PATH, m_path, other.getPath());

      m_total = other.getTotal();

      m_free = other.getFree();

      m_usable = other.getUsable();
   }

}
