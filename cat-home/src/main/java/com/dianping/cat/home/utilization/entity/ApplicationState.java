package com.dianping.cat.home.utilization.entity;

import static com.dianping.cat.home.utilization.Constants.ATTR_ID;
import static com.dianping.cat.home.utilization.Constants.ENTITY_APPLICATIONSTATE;

import com.dianping.cat.home.utilization.BaseEntity;
import com.dianping.cat.home.utilization.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class ApplicationState extends BaseEntity<ApplicationState> {
   @Setter
   private String m_id;

   @Setter
   private long m_failureCount;

   @Setter
   private double m_failurePercent;

   @Setter
   private long m_count;

   @Setter
   private double m_maxQps;

   @Setter
   private double m_avg;

   @Setter
   private double m_sum;

   @Setter
   private double m_avg95;

   public ApplicationState() {
   }

   public ApplicationState(String id) {
      m_id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitApplicationState(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ApplicationState) {
         ApplicationState _o = (ApplicationState) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public double getAvg() {
      return m_avg;
   }

   public double getAvg95() {
      return m_avg95;
   }

   public long getCount() {
      return m_count;
   }

   public long getFailureCount() {
      return m_failureCount;
   }

   public double getFailurePercent() {
      return m_failurePercent;
   }

   public String getId() {
      return m_id;
   }

   public double getMaxQps() {
      return m_maxQps;
   }

   public double getSum() {
      return m_sum;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ApplicationState other) {
      assertAttributeEquals(other, ENTITY_APPLICATIONSTATE, ATTR_ID, m_id, other.getId());

      m_failureCount = other.getFailureCount();

      m_failurePercent = other.getFailurePercent();

      m_count = other.getCount();

      m_maxQps = other.getMaxQps();

      m_avg = other.getAvg();

      m_sum = other.getSum();

      m_avg95 = other.getAvg95();
   }

}
