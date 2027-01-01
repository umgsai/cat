package com.dianping.cat.home.router.entity;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Server extends BaseEntity<Server> {
   @Setter
   private String m_id;

   @Setter
   private int m_port;

   @Setter
   private double m_weight = 1d;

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

   public String getId() {
      return m_id;
   }

   public int getPort() {
      return m_port;
   }

   public double getWeight() {
      return m_weight;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());
      hash = hash * 31 + m_port;
      hash = hash * 31 + (int) (Double.doubleToLongBits(m_weight) ^ (Double.doubleToLongBits(m_weight) >>> 32));

      return hash;
   }

   @Override
   public void mergeAttributes(Server other) {
      if (other.getId() != null) {
         m_id = other.getId();
      }

      m_port = other.getPort();

      m_weight = other.getWeight();
   }

}
