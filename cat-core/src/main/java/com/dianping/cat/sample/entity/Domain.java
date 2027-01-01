package com.dianping.cat.sample.entity;

import static com.dianping.cat.sample.Constants.ATTR_ID;
import static com.dianping.cat.sample.Constants.ENTITY_DOMAIN;

import com.dianping.cat.sample.BaseEntity;
import com.dianping.cat.sample.IVisitor;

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
   private Double sample;

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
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

         return true;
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
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_ID, id, other.getId());

      if (other.getSample() != null) {
         sample = other.getSample();
      }
   }

}
