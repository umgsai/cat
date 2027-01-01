package com.dianping.cat.home.dependency.format.entity;

import com.dianping.cat.home.dependency.format.BaseEntity;
import com.dianping.cat.home.dependency.format.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Domain extends BaseEntity<Domain> {
   @Setter
   private String m_id;

   @Setter
   private Integer m_colInside;

   public Domain() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getColInside(), _o.getColInside())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Integer getColInside() {
      return m_colInside;
   }

   public String getId() {
      return m_id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());
      hash = hash * 31 + (m_colInside == null ? 0 : m_colInside.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      if (other.getId() != null) {
         m_id = other.getId();
      }

      if (other.getColInside() != null) {
         m_colInside = other.getColInside();
      }
   }

}
