package com.dianping.cat.home.resource.entity;

import com.dianping.cat.home.resource.BaseEntity;
import com.dianping.cat.home.resource.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Resource extends BaseEntity<Resource> {
   @Setter
   private String path;

   @Setter
   private String op;

   @Setter
   private int role;

   public Resource() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitResource(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Resource) {
         Resource _o = (Resource) obj;

         if (!equals(getPath(), _o.getPath())) {
            return false;
         }

         if (!equals(getOp(), _o.getOp())) {
            return false;
         }

         if (getRole() != _o.getRole()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getOp() {
      return op;
   }

   public String getPath() {
      return path;
   }

   public int getRole() {
      return role;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (path == null ? 0 : path.hashCode());
      hash = hash * 31 + (op == null ? 0 : op.hashCode());
      hash = hash * 31 + role;

      return hash;
   }

   @Override
   public void mergeAttributes(Resource other) {
      if (other.getPath() != null) {
         path = other.getPath();
      }

      if (other.getOp() != null) {
         op = other.getOp();
      }

      role = other.getRole();
   }

}
