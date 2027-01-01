package com.dianping.cat.home.jar.entity;

import com.dianping.cat.home.jar.BaseEntity;
import com.dianping.cat.home.jar.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Jar extends BaseEntity<Jar> {
   @Setter
   private String id;

   @Setter
   private String version;

   public Jar() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitJar(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Jar) {
         Jar _o = (Jar) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getVersion(), _o.getVersion())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   public String getVersion() {
      return version;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (version == null ? 0 : version.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Jar other) {
      if (other.getId() != null) {
         id = other.getId();
      }

      if (other.getVersion() != null) {
         version = other.getVersion();
      }
   }

}
