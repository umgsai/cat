package com.dianping.cat.alarm.sender.entity;

import com.dianping.cat.alarm.sender.BaseEntity;
import com.dianping.cat.alarm.sender.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Par extends BaseEntity<Par> {
   @Setter
   @Accessors(chain = true, prefix = "m_")
   private String m_id;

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
      return m_id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Par other) {
      if (other.getId() != null) {
         m_id = other.getId();
      }
   }

}
