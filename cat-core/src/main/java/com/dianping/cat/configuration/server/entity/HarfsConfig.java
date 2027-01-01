package com.dianping.cat.configuration.server.entity;

import static com.dianping.cat.configuration.server.Constants.ATTR_ID;
import static com.dianping.cat.configuration.server.Constants.ENTITY_HARFS;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class HarfsConfig extends BaseEntity<HarfsConfig> {
   @Setter
   private String m_id;

   @Setter
   private String m_maxSize = "128M";

   @Setter
   private String m_serverUri;

   @Setter
   private String m_baseDir;

   public HarfsConfig() {
   }

   public HarfsConfig(String id) {
      m_id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitHarfs(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof HarfsConfig) {
         HarfsConfig _o = (HarfsConfig) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getBaseDir() {
      return m_baseDir;
   }

   public String getId() {
      return m_id;
   }

   public String getMaxSize() {
      return m_maxSize;
   }

   public String getServerUri() {
      return m_serverUri;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(HarfsConfig other) {
      assertAttributeEquals(other, ENTITY_HARFS, ATTR_ID, m_id, other.getId());

      if (other.getMaxSize() != null) {
         m_maxSize = other.getMaxSize();
      }

      if (other.getServerUri() != null) {
         m_serverUri = other.getServerUri();
      }

      if (other.getBaseDir() != null) {
         m_baseDir = other.getBaseDir();
      }
   }

}
