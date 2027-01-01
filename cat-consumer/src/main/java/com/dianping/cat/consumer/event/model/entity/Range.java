package com.dianping.cat.consumer.event.model.entity;

import static com.dianping.cat.consumer.event.model.Constants.ATTR_VALUE;
import static com.dianping.cat.consumer.event.model.Constants.ENTITY_RANGE;

import com.dianping.cat.consumer.event.model.BaseEntity;
import com.dianping.cat.consumer.event.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Range extends BaseEntity<Range> {
   @Getter
   @Setter
   private Integer value;

   @Getter
   @Setter
   private int count;

   @Getter
   @Setter
   private int fails;

   public Range() {
   }

   public Range(Integer value) {
      this.value = value;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRange(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Range) {
         Range _o = (Range) obj;

         if (!equals(getValue(), _o.getValue())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (value == null ? 0 : value.hashCode());

      return hash;
   }

   public Range incCount() {
      count++;
      return this;
   }

   public Range incCount(int count) {
      this.count += count;
      return this;
   }

   public Range incFails() {
      fails++;
      return this;
   }

   public Range incFails(int fails) {
      this.fails += fails;
      return this;
   }

   @Override
   public void mergeAttributes(Range other) {
      assertAttributeEquals(other, ENTITY_RANGE, ATTR_VALUE, value, other.getValue());

      count = other.getCount();

      fails = other.getFails();
   }

}
