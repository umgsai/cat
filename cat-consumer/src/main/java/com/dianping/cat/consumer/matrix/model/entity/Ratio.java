package com.dianping.cat.consumer.matrix.model.entity;

import static com.dianping.cat.consumer.matrix.model.Constants.ATTR_TYPE;
import static com.dianping.cat.consumer.matrix.model.Constants.ENTITY_RATIO;

import com.dianping.cat.consumer.matrix.model.BaseEntity;
import com.dianping.cat.consumer.matrix.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Ratio extends BaseEntity<Ratio> {
   @Getter
   @Setter
   private String type;

   @Getter
   @Setter
   private int min;

   @Getter
   @Setter
   private int max;

   @Getter
   @Setter
   private int totalCount;

   @Getter
   @Setter
   private long totalTime;

   @Getter
   @Setter
   private String url;

   public Ratio() {
   }

   public Ratio(String type) {
      this.type = type;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRatio(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Ratio) {
         Ratio _o = (Ratio) obj;

         if (!equals(getType(), _o.getType())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (type == null ? 0 : type.hashCode());

      return hash;
   }

   public Ratio incTotalCount() {
      totalCount++;
      return this;
   }

   public Ratio incTotalCount(int totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Ratio other) {
      assertAttributeEquals(other, ENTITY_RATIO, ATTR_TYPE, type, other.getType());

      min = other.getMin();

      max = other.getMax();

      totalCount = other.getTotalCount();

      totalTime = other.getTotalTime();

      if (other.getUrl() != null) {
         url = other.getUrl();
      }
   }

}
