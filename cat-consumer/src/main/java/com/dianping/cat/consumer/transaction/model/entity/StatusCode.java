package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_STATUSCODE;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StatusCode extends BaseEntity<StatusCode> {
   @Setter
   private String id;

   @Setter
   private long count;

   public StatusCode() {
   }

   public StatusCode(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStatusCode(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StatusCode) {
         StatusCode _o = (StatusCode) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public long getCount() {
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

   public StatusCode incCount() {
      count++;
      return this;
   }

   public StatusCode incCount(long count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(StatusCode other) {
      assertAttributeEquals(other, ENTITY_STATUSCODE, ATTR_ID, id, other.getId());

      count = other.getCount();
   }

}
