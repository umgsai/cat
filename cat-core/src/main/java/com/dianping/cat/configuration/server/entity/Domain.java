package com.dianping.cat.configuration.server.entity;

import static com.dianping.cat.configuration.server.Constants.ATTR_NAME;
import static com.dianping.cat.configuration.server.Constants.ENTITY_DOMAIN;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Domain extends BaseEntity<Domain> {
   @Getter
   @Setter
   private String name;

   @Getter
   @Setter
   private Integer urlThreshold;

   @Getter
   @Setter
   private Integer sqlThreshold;

   @Getter
   @Setter
   private Integer serviceThreshold;

   public Domain() {
   }

   public Domain(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_NAME, name, other.getName());

      if (other.getUrlThreshold() != null) {
         urlThreshold = other.getUrlThreshold();
      }

      if (other.getSqlThreshold() != null) {
         sqlThreshold = other.getSqlThreshold();
      }

      if (other.getServiceThreshold() != null) {
         serviceThreshold = other.getServiceThreshold();
      }
   }

}
