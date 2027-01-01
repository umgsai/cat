package com.dianping.cat.home.utilization.entity;

import static com.dianping.cat.home.utilization.Constants.ATTR_ID;
import static com.dianping.cat.home.utilization.Constants.ENTITY_APPLICATIONSTATE;

import com.dianping.cat.home.utilization.BaseEntity;
import com.dianping.cat.home.utilization.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ApplicationState extends BaseEntity<ApplicationState> {
   @Setter
   private String id;

   @Setter
   private long failureCount;

   @Setter
   private double failurePercent;

   @Setter
   private long count;

   @Setter
   private double maxQps;

   @Setter
   private double avg;

   @Setter
   private double sum;

   @Setter
   private double avg95;

   public ApplicationState() {
   }

   public ApplicationState(String id) {
      this.id = id;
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
      return avg;
   }

   public double getAvg95() {
      return avg95;
   }

   public long getCount() {
      return count;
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

   public double getMaxQps() {
      return maxQps;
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

   @Override
   public void mergeAttributes(ApplicationState other) {
      assertAttributeEquals(other, ENTITY_APPLICATIONSTATE, ATTR_ID, id, other.getId());

      failureCount = other.getFailureCount();

      failurePercent = other.getFailurePercent();

      count = other.getCount();

      maxQps = other.getMaxQps();

      avg = other.getAvg();

      sum = other.getSum();

      avg95 = other.getAvg95();
   }

}
