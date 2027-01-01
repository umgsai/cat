package com.dianping.cat.home.group.entity;

import static com.dianping.cat.home.group.Constants.ATTR_ID;
import static com.dianping.cat.home.group.Constants.ENTITY_GROUP;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.home.group.BaseEntity;
import com.dianping.cat.home.group.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Group extends BaseEntity<Group> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private List<String> ips = new ArrayList<String>();

   public Group() {
   }

   public Group(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGroup(this);
   }

   public Group addIp(String ip) {
      ips.add(ip);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Group) {
         Group _o = (Group) obj;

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

   public List<String> getIps() {
      return ips;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Group other) {
      assertAttributeEquals(other, ENTITY_GROUP, ATTR_ID, id, other.getId());

   }

}
