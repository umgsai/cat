package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_DURATION;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_GRAPH_TREND;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class GraphTrend extends BaseEntity<GraphTrend> {
   @Setter
   private int m_duration;

   @Setter
   private String m_sum = "";

   @Setter
   private String m_avg = "";

   @Setter
   private String m_count = "";

   @Setter
   private String m_fails = "";

   public GraphTrend() {
   }

   public GraphTrend(int duration) {
      m_duration = duration;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGraphTrend(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof GraphTrend) {
         GraphTrend _o = (GraphTrend) obj;

         if (getDuration() != _o.getDuration()) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getAvg() {
      return m_avg;
   }

   public String getCount() {
      return m_count;
   }

   public int getDuration() {
      return m_duration;
   }

   public String getFails() {
      return m_fails;
   }

   public String getSum() {
      return m_sum;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + m_duration;

      return hash;
   }

   @Override
   public void mergeAttributes(GraphTrend other) {
      assertAttributeEquals(other, ENTITY_GRAPH_TREND, ATTR_DURATION, m_duration, other.getDuration());

      m_sum = other.getSum();

      m_avg = other.getAvg();

      m_count = other.getCount();

      m_fails = other.getFails();
   }

}
