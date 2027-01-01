package com.dianping.cat.consumer.cross.model.entity;

import static com.dianping.cat.consumer.cross.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.cross.model.Constants.ENTITY_REMOTE;

import com.dianping.cat.consumer.cross.model.BaseEntity;
import com.dianping.cat.consumer.cross.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Remote extends BaseEntity<Remote> {
   @Setter
   private String id;

   @Setter
   private String role;

   @Setter
   private Type type;

   @Setter
   private String app;

   @Setter
   private String ip;

   public Remote() {
   }

   public Remote(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRemote(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Remote) {
         Remote _o = (Remote) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getApp() {
      return app;
   }

   public String getId() {
      return id;
   }

   public String getIp() {
      return ip;
   }

   public String getRole() {
      return role;
   }

   public Type getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Remote other) {
      assertAttributeEquals(other, ENTITY_REMOTE, ATTR_ID, id, other.getId());

      if (other.getRole() != null) {
         role = other.getRole();
      }

      if (other.getApp() != null) {
         app = other.getApp();
      }

      if (other.getIp() != null) {
         ip = other.getIp();
      }
   }

}
