package com.dianping.cat.consumer.business.model.entity;

import static com.dianping.cat.consumer.business.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.business.model.Constants.ENTITY_SEGMENT;

import com.dianping.cat.consumer.business.model.BaseEntity;
import com.dianping.cat.consumer.business.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Setter
   private Integer id;

   @Setter
   private int count;

   @Setter
   private double sum;

   @Setter
   private double avg;

   public Segment() {
   }

   public Segment(Integer id) {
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

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public double getAvg() {
      return avg;
   }

   public int getCount() {
      return count;
   }

   public Integer getId() {
      return id;
   }

   public double getSum() {
      return sum;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Segment incCount() {
      count++;
      return this;
   }

   public Segment incCount(int count) {
      this.count += count;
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

      sum = other.getSum();

      avg = other.getAvg();
   }

}
