package com.dianping.cat.home.user.entity;

import static com.dianping.cat.home.user.Constants.ATTR_ID;
import static com.dianping.cat.home.user.Constants.ENTITY_USER;

import com.dianping.cat.home.user.BaseEntity;
import com.dianping.cat.home.user.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class User extends BaseEntity<User> {
   @Setter
   private String id;

   @Setter
   private int role;

   public User() {
   }

   public User(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitUser(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof User) {
         User _o = (User) obj;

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

   public int getRole() {
      return role;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(User other) {
      assertAttributeEquals(other, ENTITY_USER, ATTR_ID, id, other.getId());

      role = other.getRole();
   }

}
