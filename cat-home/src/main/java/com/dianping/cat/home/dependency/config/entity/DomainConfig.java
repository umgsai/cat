package com.dianping.cat.home.dependency.config.entity;

import static com.dianping.cat.home.dependency.config.Constants.ATTR_ID;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_DOMAIN_CONFIG;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class DomainConfig extends BaseEntity<DomainConfig> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private int warningThreshold;

   @Getter
   @Setter
   private int errorThreshold;

   @Getter
   @Setter
   private double warningResponseTime;

   @Getter
   @Setter
   private double errorResponseTime;

   @Getter
   @Setter
   private int minCountThreshold = 100;

   public DomainConfig() {
   }

   public DomainConfig(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomainConfig(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof DomainConfig) {
         DomainConfig _o = (DomainConfig) obj;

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
   public void mergeAttributes(DomainConfig other) {
      assertAttributeEquals(other, ENTITY_DOMAIN_CONFIG, ATTR_ID, id, other.getId());

      warningThreshold = other.getWarningThreshold();

      errorThreshold = other.getErrorThreshold();

      warningResponseTime = other.getWarningResponseTime();

      errorResponseTime = other.getErrorResponseTime();

      minCountThreshold = other.getMinCountThreshold();
   }

}
