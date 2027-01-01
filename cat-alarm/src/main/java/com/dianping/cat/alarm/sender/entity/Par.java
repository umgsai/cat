package com.dianping.cat.alarm.sender.entity;

import com.dianping.cat.alarm.sender.BaseEntity;
import com.dianping.cat.alarm.sender.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Par extends BaseEntity<Par> {
   @Setter
   @Accessors(chain = true)
   private String id;

   public Par() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitPar(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Par) {
         Par _o = (Par) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Par other) {
      if (other.getId() != null) {
         id = other.getId();
      }
   }

}
