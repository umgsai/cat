package com.dianping.cat.home.exception.entity;

import static com.dianping.cat.home.exception.Constants.ATTR_ID;
import static com.dianping.cat.home.exception.Constants.ENTITY_EXCEPTION_LIMIT;

import com.dianping.cat.home.exception.BaseEntity;
import com.dianping.cat.home.exception.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ExceptionLimit extends BaseEntity<ExceptionLimit> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String domain;

   @Getter
   @Setter
   private String name;

   @Getter
   @Setter
   private int warning;

   @Getter
   @Setter
   private int error;

   @Getter
   @Setter
   private Boolean available;

   public ExceptionLimit() {
   }

   public ExceptionLimit(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExceptionLimit(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ExceptionLimit) {
         ExceptionLimit _o = (ExceptionLimit) obj;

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

   public boolean isAvailable() {
      return available != null && available.booleanValue();
   }

   @Override
   public void mergeAttributes(ExceptionLimit other) {
      assertAttributeEquals(other, ENTITY_EXCEPTION_LIMIT, ATTR_ID, id, other.getId());

      if (other.getDomain() != null) {
         domain = other.getDomain();
      }

      if (other.getName() != null) {
         name = other.getName();
      }

      warning = other.getWarning();

      error = other.getError();

      if (other.getAvailable() != null) {
         available = other.getAvailable();
      }
   }

}
