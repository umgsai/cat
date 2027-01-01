package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_SEGMENT;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Setter
   private int id;

   @Setter
   private long count;

   @Setter
   private double avg;

   @Setter
   private double sum;

   @Setter
   private long error;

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

   public double getAvg() {
      return avg;
   }

   public long getCount() {
      return count;
   }

   public long getError() {
      return error;
   }

   public int getId() {
      return id;
   }

   public long getLongCount() {
      return longCount;
   }

   public double getSum() {
      return sum;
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
