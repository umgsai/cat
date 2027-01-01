package com.dianping.cat.consumer.dependency.model.entity;

import static com.dianping.cat.consumer.dependency.model.Constants.ATTR_KEY;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_DEPENDENCY;

import com.dianping.cat.consumer.dependency.model.BaseEntity;
import com.dianping.cat.consumer.dependency.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Dependency extends BaseEntity<Dependency> {
   @Setter
   private String type;

   @Setter
   private String target;

   @Setter
   private long totalCount;

   @Setter
   private double avg;

   @Setter
   private long errorCount;

   @Setter
   private String key;

   @Setter
   private double sum;

   public Dependency() {
   }

   public Dependency(String key) {
      this.key = key;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDependency(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Dependency) {
         Dependency _o = (Dependency) obj;

         if (!equals(getKey(), _o.getKey())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public double getAvg() {
      return avg;
   }

   public long getErrorCount() {
      return errorCount;
   }

   public String getKey() {
      return key;
   }

   public double getSum() {
      return sum;
   }

   public String getTarget() {
      return target;
   }

   public long getTotalCount() {
      return totalCount;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (key == null ? 0 : key.hashCode());

      return hash;
   }

   public Dependency incErrorCount() {
      errorCount++;
      return this;
   }

   public Dependency incErrorCount(long errorCount) {
      this.errorCount += errorCount;
      return this;
   }

   public Dependency incTotalCount() {
      totalCount++;
      return this;
   }

   public Dependency incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Dependency other) {
      assertAttributeEquals(other, ENTITY_DEPENDENCY, ATTR_KEY, key, other.getKey());

      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getTarget() != null) {
         target = other.getTarget();
      }

      totalCount = other.getTotalCount();

      avg = other.getAvg();

      errorCount = other.getErrorCount();

      sum = other.getSum();
   }

}
