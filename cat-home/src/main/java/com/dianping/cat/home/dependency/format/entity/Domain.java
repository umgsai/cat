package com.dianping.cat.home.dependency.format.entity;

import com.dianping.cat.home.dependency.format.BaseEntity;
import com.dianping.cat.home.dependency.format.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Domain extends BaseEntity<Domain> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private Integer colInside;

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

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (colInside == null ? 0 : colInside.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      if (other.getId() != null) {
         id = other.getId();
      }

      if (other.getColInside() != null) {
         colInside = other.getColInside();
      }
   }

}
