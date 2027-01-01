package com.dianping.cat.home.router.entity;

import static com.dianping.cat.home.router.Constants.ATTR_ID;
import static com.dianping.cat.home.router.Constants.ENTITY_DEFAULT_SERVER;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class DefaultServer extends BaseEntity<DefaultServer> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private double weight = 1d;

   @Getter
   @Setter
   private int port;

   @Getter
   @Setter
   private boolean enable;

   public DefaultServer() {
   }

   public DefaultServer(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDefaultServer(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof DefaultServer) {
         DefaultServer _o = (DefaultServer) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Tolerate
   public boolean getEnable() {
      return enable;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(DefaultServer other) {
      assertAttributeEquals(other, ENTITY_DEFAULT_SERVER, ATTR_ID, id, other.getId());

      weight = other.getWeight();

      port = other.getPort();

      enable = other.getEnable();
   }

}
