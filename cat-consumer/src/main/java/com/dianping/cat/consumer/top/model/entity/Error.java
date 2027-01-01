package com.dianping.cat.consumer.top.model.entity;

import static com.dianping.cat.consumer.top.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.top.model.Constants.ENTITY_ERROR;

import com.dianping.cat.consumer.top.model.BaseEntity;
import com.dianping.cat.consumer.top.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Error extends BaseEntity<Error> {
   @Setter
   private String id;

   @Setter
   private int count;

   public Error() {
   }

   public Error(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitError(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Error) {
         Error _o = (Error) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public int getCount() {
      return count;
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

   public Error incCount() {
      count++;
      return this;
   }

   public Error incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Error other) {
      assertAttributeEquals(other, ENTITY_ERROR, ATTR_ID, id, other.getId());

      count = other.getCount();
   }

}
