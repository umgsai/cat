package com.dianping.cat.home.service.client.entity;

import static com.dianping.cat.home.service.client.Constants.ATTR_ID;
import static com.dianping.cat.home.service.client.Constants.ENTITY_METHOD;

import com.dianping.cat.home.service.client.BaseEntity;
import com.dianping.cat.home.service.client.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Method extends BaseEntity<Method> {
   @Setter
   private String m_id;

   @Setter
   private String m_service;

   @Setter
   private long m_totalCount;

   @Setter
   private long m_failureCount;

   @Setter
   private double m_failurePercent;

   @Setter
   private double m_sum;

   @Setter
   private double m_avg;

   @Setter
   private double m_qps;

   @Setter
   private double m_timeout;

   public Method() {
   }

   public Method(String id) {
      m_id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMethod(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Method) {
         Method _o = (Method) obj;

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

   public long getFailureCount() {
      return m_failureCount;
   }

   public double getFailurePercent() {
      return m_failurePercent;
   }

   public String getId() {
      return m_id;
   }

   public double getQps() {
      return m_qps;
   }

   public String getService() {
      return m_service;
   }

   public double getSum() {
      return m_sum;
   }

   public double getTimeout() {
      return m_timeout;
   }

   public long getTotalCount() {
      return m_totalCount;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   public Method incFailureCount() {
      m_failureCount++;
      return this;
   }

   public Method incFailureCount(long failureCount) {
      m_failureCount += failureCount;
      return this;
   }

   public Method incSum() {
      m_sum++;
      return this;
   }

   public Method incSum(double sum) {
      m_sum += sum;
      return this;
   }

   public Method incTotalCount() {
      m_totalCount++;
      return this;
   }

   public Method incTotalCount(long totalCount) {
      m_totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Method other) {
      assertAttributeEquals(other, ENTITY_METHOD, ATTR_ID, m_id, other.getId());

      if (other.getService() != null) {
         m_service = other.getService();
      }

      m_totalCount = other.getTotalCount();

      m_failureCount = other.getFailureCount();

      m_failurePercent = other.getFailurePercent();

      m_sum = other.getSum();

      m_avg = other.getAvg();

      m_qps = other.getQps();

      m_timeout = other.getTimeout();
   }

}
