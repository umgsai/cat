package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_SEGMENT;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Getter
   @Setter
   private int id;

   @Getter
   @Setter
   private long count;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private long error;

   @Getter
   @Setter
   private long longCount;

   public Segment() {
   }

   public Segment(int id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSegment(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Segment) {
         Segment _o = (Segment) obj;

         if (getId() != _o.getId()) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + id;

      return hash;
   }

   public Segment incCount() {
      count++;
      return this;
   }

   public Segment incCount(long count) {
      this.count += count;
      return this;
   }

   public Segment incError() {
      error++;
      return this;
   }

   public Segment incError(long error) {
      this.error += error;
      return this;
   }

   public Segment incLongCount() {
      longCount++;
      return this;
   }

   public Segment incLongCount(long longCount) {
      this.longCount += longCount;
      return this;
   }

   public Segment incSum() {
      sum++;
      return this;
   }

   public Segment incSum(double sum) {
      this.sum += sum;
      return this;
   }

   @Override
   public void mergeAttributes(Segment other) {
      assertAttributeEquals(other, ENTITY_SEGMENT, ATTR_ID, id, other.getId());

      count = other.getCount();

      avg = other.getAvg();

      sum = other.getSum();

      error = other.getError();

      longCount = other.getLongCount();
   }

}
