package com.dianping.cat.consumer.dependency.model.entity;

import static com.dianping.cat.consumer.dependency.model.Constants.ATTR_NAME;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_INDEX;

import com.dianping.cat.consumer.dependency.model.BaseEntity;
import com.dianping.cat.consumer.dependency.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Index extends BaseEntity<Index> {
   @Getter
   @Setter
   private String name;

   @Getter
   @Setter
   private long totalCount;

   @Getter
   @Setter
   private long errorCount;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private double avg;

   public Index() {
   }

   public Index(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitIndex(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Index) {
         Index _o = (Index) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   public Index incErrorCount() {
      errorCount++;
      return this;
   }

   public Index incErrorCount(long errorCount) {
      this.errorCount += errorCount;
      return this;
   }

   public Index incTotalCount() {
      totalCount++;
      return this;
   }

   public Index incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Index other) {
      assertAttributeEquals(other, ENTITY_INDEX, ATTR_NAME, name, other.getName());

      totalCount = other.getTotalCount();

      errorCount = other.getErrorCount();

      sum = other.getSum();

      avg = other.getAvg();
   }

}
