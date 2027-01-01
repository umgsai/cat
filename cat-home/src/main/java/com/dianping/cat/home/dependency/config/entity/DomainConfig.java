package com.dianping.cat.home.dependency.config.entity;

import static com.dianping.cat.home.dependency.config.Constants.ATTR_ID;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_DOMAIN_CONFIG;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class DomainConfig extends BaseEntity<DomainConfig> {
   @Setter
   private String m_id;

   @Setter
   private int m_warningThreshold;

   @Setter
   private int m_errorThreshold;

   @Setter
   private double m_warningResponseTime;

   @Setter
   private double m_errorResponseTime;

   @Setter
   private int m_minCountThreshold = 100;

   public DomainConfig() {
   }

   public DomainConfig(String id) {
      m_id = id;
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
      return m_errorResponseTime;
   }

   public int getErrorThreshold() {
      return m_errorThreshold;
   }

   public String getId() {
      return m_id;
   }

   public int getMinCountThreshold() {
      return m_minCountThreshold;
   }

   public double getWarningResponseTime() {
      return m_warningResponseTime;
   }

   public int getWarningThreshold() {
      return m_warningThreshold;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(DomainConfig other) {
      assertAttributeEquals(other, ENTITY_DOMAIN_CONFIG, ATTR_ID, m_id, other.getId());

      m_warningThreshold = other.getWarningThreshold();

      m_errorThreshold = other.getErrorThreshold();

      m_warningResponseTime = other.getWarningResponseTime();

      m_errorResponseTime = other.getErrorResponseTime();

      m_minCountThreshold = other.getMinCountThreshold();
   }

}
