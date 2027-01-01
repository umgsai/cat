package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class GcInfo extends BaseEntity<GcInfo> {
   @Setter
   private String name;

   @Setter
   private long count;

   @Setter
   private long time;

   public GcInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGc(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof GcInfo) {
         GcInfo _o = (GcInfo) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         if (getCount() != _o.getCount()) {
            return false;
         }

         if (getTime() != _o.getTime()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public long getCount() {
      return count;
   }

   public String getName() {
      return name;
   }

   public long getTime() {
      return time;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());
      hash = hash * 31 + (int) (count ^ (count >>> 32));
      hash = hash * 31 + (int) (time ^ (time >>> 32));

      return hash;
   }

   @Override
   public void mergeAttributes(GcInfo other) {
      if (other.getName() != null) {
         name = other.getName();
      }

      count = other.getCount();

      time = other.getTime();
   }

}
