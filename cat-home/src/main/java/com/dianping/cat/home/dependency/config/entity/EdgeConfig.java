package com.dianping.cat.home.dependency.config.entity;

import static com.dianping.cat.home.dependency.config.Constants.ATTR_KEY;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_EDGE_CONFIG;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class EdgeConfig extends BaseEntity<EdgeConfig> {
   @Setter
   private String m_key;

   @Setter
   private String m_type;

   @Setter
   private String m_from;

   @Setter
   private String m_to;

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

   public EdgeConfig() {
   }

   public EdgeConfig(String key) {
      m_key = key;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitEdgeConfig(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof EdgeConfig) {
         EdgeConfig _o = (EdgeConfig) obj;

         if (!equals(getKey(), _o.getKey())) {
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

   public String getFrom() {
      return m_from;
   }

   public String getKey() {
      return m_key;
   }

   public int getMinCountThreshold() {
      return m_minCountThreshold;
   }

   public String getTo() {
      return m_to;
   }

   public String getType() {
      return m_type;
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

      hash = hash * 31 + (m_key == null ? 0 : m_key.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(EdgeConfig other) {
      assertAttributeEquals(other, ENTITY_EDGE_CONFIG, ATTR_KEY, m_key, other.getKey());

      if (other.getType() != null) {
         m_type = other.getType();
      }

      if (other.getFrom() != null) {
         m_from = other.getFrom();
      }

      if (other.getTo() != null) {
         m_to = other.getTo();
      }

      m_warningThreshold = other.getWarningThreshold();

      m_errorThreshold = other.getErrorThreshold();

      m_warningResponseTime = other.getWarningResponseTime();

      m_errorResponseTime = other.getErrorResponseTime();

      m_minCountThreshold = other.getMinCountThreshold();
   }

}
