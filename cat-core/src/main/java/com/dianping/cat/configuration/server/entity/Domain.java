package com.dianping.cat.configuration.server.entity;

import static com.dianping.cat.configuration.server.Constants.ATTR_NAME;
import static com.dianping.cat.configuration.server.Constants.ENTITY_DOMAIN;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Domain extends BaseEntity<Domain> {
   @Setter
   private String m_name;

   @Setter
   private Integer m_urlThreshold;

   @Setter
   private Integer m_sqlThreshold;

   @Setter
   private Integer m_serviceThreshold;

   public Domain() {
   }

   public Domain(String name) {
      m_name = name;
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

   public String getName() {
      return m_name;
   }

   public Integer getServiceThreshold() {
      return m_serviceThreshold;
   }

   public Integer getSqlThreshold() {
      return m_sqlThreshold;
   }

   public Integer getUrlThreshold() {
      return m_urlThreshold;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_name == null ? 0 : m_name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_NAME, m_name, other.getName());

      if (other.getUrlThreshold() != null) {
         m_urlThreshold = other.getUrlThreshold();
      }

      if (other.getSqlThreshold() != null) {
         m_sqlThreshold = other.getSqlThreshold();
      }

      if (other.getServiceThreshold() != null) {
         m_serviceThreshold = other.getServiceThreshold();
      }
   }

}
