package com.dianping.cat.configuration.model.entity;

import static com.dianping.cat.configuration.model.Constants.ATTR_IP;
import static com.dianping.cat.configuration.model.Constants.ENTITY_SERVER;

import com.dianping.cat.configuration.model.BaseEntity;
import com.dianping.cat.configuration.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Server extends BaseEntity<Server> {
   @Setter
   private String m_ip;

   @Setter
   private int m_port = 2280;

   @Setter
   private int m_httpPort = 8080;

   @Setter
   private boolean m_enabled = true;

   public Server() {
   }

   public Server(String ip) {
      m_ip = ip;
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
      return m_enabled;
   }

   public int getHttpPort() {
      return m_httpPort;
   }

   public String getIp() {
      return m_ip;
   }

   public int getPort() {
      return m_port;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_ip == null ? 0 : m_ip.hashCode());

      return hash;
   }

   public boolean isEnabled() {
      return m_enabled;
   }

   @Override
   public void mergeAttributes(Server other) {
      assertAttributeEquals(other, ENTITY_SERVER, ATTR_IP, m_ip, other.getIp());

      m_port = other.getPort();

      m_httpPort = other.getHttpPort();

      m_enabled = other.getEnabled();
   }

}
