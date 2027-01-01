package com.dianping.cat.configuration.model.entity;

import com.dianping.cat.configuration.model.BaseEntity;
import com.dianping.cat.configuration.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Host extends BaseEntity<Host> {
   @Setter
   private String name;

   @Setter
   private String ip;

   @Setter
   private Integer id;

   @Setter
   private boolean enabled = true;

   public Host() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitHost(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Host) {
         Host _o = (Host) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         if (!equals(getIp(), _o.getIp())) {
            return false;
         }

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (getEnabled() != _o.getEnabled()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public boolean getEnabled() {
      return enabled;
   }

   public Integer getId() {
      return id;
   }

   public String getIp() {
      return ip;
   }

   public String getName() {
      return name;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());
      hash = hash * 31 + (ip == null ? 0 : ip.hashCode());
      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (enabled ? 1 : 0);

      return hash;
   }

   public boolean isEnabled() {
      return enabled;
   }

   @Override
   public void mergeAttributes(Host other) {
      if (other.getName() != null) {
         name = other.getName();
      }

      if (other.getIp() != null) {
         ip = other.getIp();
      }

      if (other.getId() != null) {
         id = other.getId();
      }

      enabled = other.getEnabled();
   }

}
