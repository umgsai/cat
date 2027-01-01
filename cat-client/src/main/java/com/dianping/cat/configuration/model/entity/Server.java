package com.dianping.cat.configuration.model.entity;

import static com.dianping.cat.configuration.model.Constants.ATTR_IP;
import static com.dianping.cat.configuration.model.Constants.ENTITY_SERVER;

import com.dianping.cat.configuration.model.BaseEntity;
import com.dianping.cat.configuration.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class Server extends BaseEntity<Server> {
   @Getter
   @Setter
   private String ip;

   @Getter
   @Setter
   private int port = 2280;

   @Getter
   @Setter
   private int httpPort = 8080;

   @Getter
   @Setter
   private boolean enabled = true;

   public Server() {
   }

   public Server(String ip) {
      this.ip = ip;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServer(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Server) {
         Server _o = (Server) obj;

         if (!equals(getIp(), _o.getIp())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Tolerate
   public boolean getEnabled() {
      return enabled;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (ip == null ? 0 : ip.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Server other) {
      assertAttributeEquals(other, ENTITY_SERVER, ATTR_IP, ip, other.getIp());

      port = other.getPort();

      httpPort = other.getHttpPort();

      enabled = other.getEnabled();
   }

}
