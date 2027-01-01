package com.dianping.cat.configuration.server.filter.entity;

import static com.dianping.cat.configuration.server.filter.Constants.ATTR_ID;
import static com.dianping.cat.configuration.server.filter.Constants.ENTITY_CRASH_LOG_DOMAIN;

import com.dianping.cat.configuration.server.filter.BaseEntity;
import com.dianping.cat.configuration.server.filter.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class CrashLogDomain extends BaseEntity<CrashLogDomain> {
   @Setter
   private String id;

   @Setter
   private String title;

   public CrashLogDomain() {
   }

   public CrashLogDomain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitCrashLogDomain(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof CrashLogDomain) {
         CrashLogDomain _o = (CrashLogDomain) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   public String getTitle() {
      return title;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(CrashLogDomain other) {
      assertAttributeEquals(other, ENTITY_CRASH_LOG_DOMAIN, ATTR_ID, id, other.getId());

      if (other.getTitle() != null) {
         title = other.getTitle();
      }
   }

}
