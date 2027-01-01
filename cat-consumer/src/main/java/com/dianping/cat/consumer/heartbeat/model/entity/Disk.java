package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_PATH;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_DISK;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Disk extends BaseEntity<Disk> {
   @Setter
   private String path;

   @Setter
   private long total;

   @Setter
   private long free;

   @Setter
   private long usable;

   public Disk() {
   }

   public Disk(String path) {
      this.path = path;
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
      return free;
   }

   public String getPath() {
      return path;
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

      hash = hash * 31 + (path == null ? 0 : path.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Disk other) {
      assertAttributeEquals(other, ENTITY_DISK, ATTR_PATH, path, other.getPath());

      total = other.getTotal();

      free = other.getFree();

      usable = other.getUsable();
   }

}
