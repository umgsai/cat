package com.dianping.cat.home.exception.entity;

import static com.dianping.cat.home.exception.Constants.ATTR_ID;
import static com.dianping.cat.home.exception.Constants.ENTITY_EXCEPTION_EXCLUDE;

import com.dianping.cat.home.exception.BaseEntity;
import com.dianping.cat.home.exception.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ExceptionExclude extends BaseEntity<ExceptionExclude> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String domain;

   @Getter
   @Setter
   private String name;

   public ExceptionExclude() {
   }

   public ExceptionExclude(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExceptionExclude(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ExceptionExclude) {
         ExceptionExclude _o = (ExceptionExclude) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ExceptionExclude other) {
      assertAttributeEquals(other, ENTITY_EXCEPTION_EXCLUDE, ATTR_ID, id, other.getId());

      if (other.getDomain() != null) {
         domain = other.getDomain();
      }

      if (other.getName() != null) {
         name = other.getName();
      }
   }

}
