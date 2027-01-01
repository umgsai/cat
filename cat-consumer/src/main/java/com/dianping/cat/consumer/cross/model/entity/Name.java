package com.dianping.cat.consumer.cross.model.entity;

import static com.dianping.cat.consumer.cross.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.cross.model.Constants.ENTITY_NAME;

import com.dianping.cat.consumer.cross.model.BaseEntity;
import com.dianping.cat.consumer.cross.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Name extends BaseEntity<Name> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private long totalCount;

   @Getter
   @Setter
   private int failCount;

   @Getter
   @Setter
   private double failPercent;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private double tps;

   public Name() {
   }

   public Name(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitName(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Name) {
         Name _o = (Name) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Name incFailCount() {
      failCount++;
      return this;
   }

   public Name incFailCount(int failCount) {
      this.failCount += failCount;
      return this;
   }

   public Name incTotalCount() {
      totalCount++;
      return this;
   }

   public Name incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Name other) {
      assertAttributeEquals(other, ENTITY_NAME, ATTR_ID, id, other.getId());

      totalCount = other.getTotalCount();

      failCount = other.getFailCount();

      failPercent = other.getFailPercent();

      avg = other.getAvg();

      sum = other.getSum();

      tps = other.getTps();
   }

}
