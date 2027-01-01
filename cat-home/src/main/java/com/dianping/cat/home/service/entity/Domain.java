package com.dianping.cat.home.service.entity;

import static com.dianping.cat.home.service.Constants.ATTR_ID;
import static com.dianping.cat.home.service.Constants.ENTITY_DOMAIN;

import com.dianping.cat.home.service.BaseEntity;
import com.dianping.cat.home.service.IVisitor;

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

   @Setter
   private double qps;

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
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

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_ID, id, other.getId());

   }

}
