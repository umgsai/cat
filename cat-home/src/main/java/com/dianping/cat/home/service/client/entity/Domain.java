package com.dianping.cat.home.service.client.entity;

import static com.dianping.cat.home.service.client.Constants.ATTR_ID;
import static com.dianping.cat.home.service.client.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.service.client.BaseEntity;
import com.dianping.cat.home.service.client.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Domain extends BaseEntity<Domain> {
   @Setter
   private String id;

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

   private Map<String, Method> methods = new LinkedHashMap<String, Method>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addMethod(Method method) {
      methods.put(method.getId(), method);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Method findMethod(String id) {
      return methods.get(id);
   }

   public Method findOrCreateMethod(String id) {
      Method method = methods.get(id);

      if (method == null) {
         synchronized (methods) {
            method = methods.get(id);

            if (method == null) {
               method = new Method(id);
               methods.put(id, method);
            }
         }
      }

      return method;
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

   public Map<String, Method> getMethods() {
      return methods;
   }

   public double getSum() {
      return sum;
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

   public Domain incFailureCount() {
      failureCount++;
      return this;
   }

   public Domain incFailureCount(long failureCount) {
      this.failureCount += failureCount;
      return this;
   }

   public Domain incSum() {
      sum++;
      return this;
   }

   public Domain incSum(double sum) {
      this.sum += sum;
      return this;
   }

   public Domain incTotalCount() {
      totalCount++;
      return this;
   }

   public Domain incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_ID, id, other.getId());

      totalCount = other.getTotalCount();

      failureCount = other.getFailureCount();

      failurePercent = other.getFailurePercent();

      sum = other.getSum();

      avg = other.getAvg();
   }

   public Method removeMethod(String id) {
      return methods.remove(id);
   }

}
