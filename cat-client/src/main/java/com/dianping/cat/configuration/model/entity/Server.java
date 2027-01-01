package com.dianping.cat.configuration.model.entity;

import static com.dianping.cat.configuration.model.Constants.ATTR_IP;
import static com.dianping.cat.configuration.model.Constants.ENTITY_SERVER;

import com.dianping.cat.configuration.model.BaseEntity;
import com.dianping.cat.configuration.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Server extends BaseEntity<Server> {
   @Setter
   private String ip;

   @Setter
   private int port = 2280;

   @Setter
   private int httpPort = 8080;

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

   public boolean getEnabled() {
      return enabled;
   }

   public int getHttpPort() {
      return httpPort;
   }

   public String getIp() {
      return ip;
   }

   public int getPort() {
      return port;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (ip == null ? 0 : ip.hashCode());

      return hash;
   }

   public boolean isEnabled() {
      return enabled;
   }

   @Override
   public void mergeAttributes(Server other) {
      assertAttributeEquals(other, ENTITY_SERVER, ATTR_IP, ip, other.getIp());

      port = other.getPort();

      httpPort = other.getHttpPort();

      enabled = other.getEnabled();
   }

}
