package com.dianping.cat.home.heavy.entity;

import static com.dianping.cat.home.heavy.Constants.ATTR_KEY;
import static com.dianping.cat.home.heavy.Constants.ENTITY_SERVICE;

import com.dianping.cat.home.heavy.BaseEntity;
import com.dianping.cat.home.heavy.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Service extends BaseEntity<Service> {
   @Setter
   private String domain;

   @Setter
   private String name;

   @Setter
   private String logview;

   @Setter
   private long count;

   @Setter
   private String key;

   public Service() {
   }

   public Service(String key) {
      this.key = key;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitService(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Service) {
         Service _o = (Service) obj;

         if (!equals(getKey(), _o.getKey())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public long getCount() {
      return count;
   }

   public String getDomain() {
      return domain;
   }

   public String getKey() {
      return key;
   }

   public String getLogview() {
      return logview;
   }

   public String getName() {
      return name;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (key == null ? 0 : key.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Service other) {
      assertAttributeEquals(other, ENTITY_SERVICE, ATTR_KEY, key, other.getKey());

      if (other.getDomain() != null) {
         domain = other.getDomain();
      }

      if (other.getName() != null) {
         name = other.getName();
      }

      if (other.getLogview() != null) {
         logview = other.getLogview();
      }

      count = other.getCount();
   }

}
