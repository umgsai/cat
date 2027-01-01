package com.dianping.cat.configuration.server.entity;

import static com.dianping.cat.configuration.server.Constants.ATTR_ID;
import static com.dianping.cat.configuration.server.Constants.ENTITY_HARFS;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class HarfsConfig extends BaseEntity<HarfsConfig> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String maxSize = "128M";

   @Getter
   @Setter
   private String serverUri;

   @Getter
   @Setter
   private String baseDir;

   public HarfsConfig() {
   }

   public HarfsConfig(String id) {
      this.id = id;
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

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(HarfsConfig other) {
      assertAttributeEquals(other, ENTITY_HARFS, ATTR_ID, id, other.getId());

      if (other.getMaxSize() != null) {
         maxSize = other.getMaxSize();
      }

      if (other.getServerUri() != null) {
         serverUri = other.getServerUri();
      }

      if (other.getBaseDir() != null) {
         baseDir = other.getBaseDir();
      }
   }

}
