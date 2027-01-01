package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_SEGMENT;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Segment extends BaseEntity<Segment> {
   @Setter
   private int m_id;

   @Setter
   private long m_count;

   @Setter
   private double m_avg;

   @Setter
   private double m_sum;

   @Setter
   private long m_error;

   @Setter
   private long m_longCount;

   public Segment() {
   }

   public Segment(int id) {
      m_id = id;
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
      return m_avg;
   }

   public long getCount() {
      return m_count;
   }

   public long getError() {
      return m_error;
   }

   public int getId() {
      return m_id;
   }

   public long getLongCount() {
      return m_longCount;
   }

   public double getSum() {
      return m_sum;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + m_id;

      return hash;
   }

   public Segment incCount() {
      m_count++;
      return this;
   }

   public Segment incCount(long count) {
      m_count += count;
      return this;
   }

   public Segment incError() {
      m_error++;
      return this;
   }

   public Segment incError(long error) {
      m_error += error;
      return this;
   }

   public Segment incLongCount() {
      m_longCount++;
      return this;
   }

   public Segment incLongCount(long longCount) {
      m_longCount += longCount;
      return this;
   }

   public Segment incSum() {
      m_sum++;
      return this;
   }

   public Segment incSum(double sum) {
      m_sum += sum;
      return this;
   }

   @Override
   public void mergeAttributes(Segment other) {
      assertAttributeEquals(other, ENTITY_SEGMENT, ATTR_ID, m_id, other.getId());

      m_count = other.getCount();

      m_avg = other.getAvg();

      m_sum = other.getSum();

      m_error = other.getError();

      m_longCount = other.getLongCount();
   }

}
