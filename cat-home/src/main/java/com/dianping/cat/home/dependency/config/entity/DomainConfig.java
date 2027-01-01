package com.dianping.cat.home.dependency.config.entity;

import static com.dianping.cat.home.dependency.config.Constants.ATTR_ID;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_DOMAIN_CONFIG;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class DomainConfig extends BaseEntity<DomainConfig> {
   @Setter
   private String id;

   @Setter
   private int warningThreshold;

   @Setter
   private int errorThreshold;

   @Setter
   private double warningResponseTime;

   @Setter
   private double errorResponseTime;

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

   public double getErrorResponseTime() {
      return errorResponseTime;
   }

   public int getErrorThreshold() {
      return errorThreshold;
   }

   public String getId() {
      return id;
   }

   public int getMinCountThreshold() {
      return minCountThreshold;
   }

   public double getWarningResponseTime() {
      return warningResponseTime;
   }

   public int getWarningThreshold() {
      return warningThreshold;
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
