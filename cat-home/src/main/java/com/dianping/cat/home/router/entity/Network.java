package com.dianping.cat.home.router.entity;

import static com.dianping.cat.home.router.Constants.ATTR_ID;
import static com.dianping.cat.home.router.Constants.ENTITY_NETWORK;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Network extends BaseEntity<Network> {
   @Setter
   @Accessors(chain = true)
   private String id;

   public Network() {
   }

   public Network(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitNetwork(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Network) {
         Network _o = (Network) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Network other) {
      assertAttributeEquals(other, ENTITY_NETWORK, ATTR_ID, id, other.getId());

   }

}
