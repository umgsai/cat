package com.dianping.cat.home.service.client.entity;

import static com.dianping.cat.home.service.client.Constants.ATTR_ID;
import static com.dianping.cat.home.service.client.Constants.ENTITY_METHOD;

import com.dianping.cat.home.service.client.BaseEntity;
import com.dianping.cat.home.service.client.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Method extends BaseEntity<Method> {
   @Setter
   private String id;

   @Setter
   private String service;

   @Setter
   private long totalCount;

   @Setter
   private long failureCount;

   @Setter
   private double failurePercent;

   @Setter
   private double sum;

   @Setter
   private double avg;

   @Setter
   private double qps;

   @Setter
   private double timeout;

   public Method() {
   }

   public Method(String id) {
      this.id = id;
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
      return avg;
   }

   public long getFailureCount() {
      return failureCount;
   }

   public double getFailurePercent() {
      return failurePercent;
   }

   public String getId() {
      return id;
   }

   public double getQps() {
      return qps;
   }

   public String getService() {
      return service;
   }

   public double getSum() {
      return sum;
   }

   public double getTimeout() {
      return timeout;
   }

   public long getTotalCount() {
      return totalCount;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Method incFailureCount() {
      failureCount++;
      return this;
   }

   public Method incFailureCount(long failureCount) {
      this.failureCount += failureCount;
      return this;
   }

   public Method incSum() {
      sum++;
      return this;
   }

   public Method incSum(double sum) {
      this.sum += sum;
      return this;
   }

   public Method incTotalCount() {
      totalCount++;
      return this;
   }

   public Method incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Method other) {
      assertAttributeEquals(other, ENTITY_METHOD, ATTR_ID, id, other.getId());

      if (other.getService() != null) {
         service = other.getService();
      }

      totalCount = other.getTotalCount();

      failureCount = other.getFailureCount();

      failurePercent = other.getFailurePercent();

      sum = other.getSum();

      avg = other.getAvg();

      qps = other.getQps();

      timeout = other.getTimeout();
   }

}
