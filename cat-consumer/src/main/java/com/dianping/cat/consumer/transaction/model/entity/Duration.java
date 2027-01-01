package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_VALUE;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_DURATION;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Duration extends BaseEntity<Duration> {
   @Setter
   private int value;

   @Setter
   private int count;

   public Duration() {
   }

   public Duration(int value) {
      this.value = value;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDuration(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Duration) {
         Duration _o = (Duration) obj;

         if (getValue() != _o.getValue()) {
            return false;
         }

         return true;
      }

      return false;
   }

   public int getCount() {
      return count;
   }

   public int getValue() {
      return value;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + value;

      return hash;
   }

   public Duration incCount() {
      count++;
      return this;
   }

   public Duration incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Duration other) {
      assertAttributeEquals(other, ENTITY_DURATION, ATTR_VALUE, value, other.getValue());

      count = other.getCount();
   }

}
