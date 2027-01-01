package com.dianping.cat.consumer.dependency.model.entity;

import static com.dianping.cat.consumer.dependency.model.Constants.ATTR_KEY;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_DEPENDENCY;

import com.dianping.cat.consumer.dependency.model.BaseEntity;
import com.dianping.cat.consumer.dependency.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Dependency extends BaseEntity<Dependency> {
   @Getter
   @Setter
   private String type;

   @Getter
   @Setter
   private String target;

   @Getter
   @Setter
   private long totalCount;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private long errorCount;

   @Getter
   @Setter
   private String key;

   @Getter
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
