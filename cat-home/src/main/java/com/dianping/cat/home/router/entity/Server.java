package com.dianping.cat.home.router.entity;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Server extends BaseEntity<Server> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private int port;

   @Getter
   @Setter
   private double weight = 1d;

   public Server() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServer(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Server) {
         Server _o = (Server) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (getPort() != _o.getPort()) {
            return false;
         }

         if (getWeight() != _o.getWeight()) {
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
      hash = hash * 31 + port;
      hash = hash * 31 + (int) (Double.doubleToLongBits(weight) ^ (Double.doubleToLongBits(weight) >>> 32));

      return hash;
   }

   @Override
   public void mergeAttributes(Server other) {
      if (other.getId() != null) {
         id = other.getId();
      }

      port = other.getPort();

      weight = other.getWeight();
   }

}
