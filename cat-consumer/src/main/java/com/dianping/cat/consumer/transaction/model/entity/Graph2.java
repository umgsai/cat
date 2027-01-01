package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_DURATION;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_GRAPH2;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Graph2 extends BaseEntity<Graph2> {
   @Getter
   @Setter
   private int duration;

   @Getter
   @Setter
   private String sum = "";

   @Getter
   @Setter
   private String avg = "";

   @Getter
   @Setter
   private String count = "";

   @Getter
   @Setter
   private String fails = "";

   public Graph2() {
   }

   public Graph2(int duration) {
      this.duration = duration;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGraph2(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Graph2) {
         Graph2 _o = (Graph2) obj;

         if (getDuration() != _o.getDuration()) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + duration;

      return hash;
   }

   @Override
   public void mergeAttributes(Graph2 other) {
      assertAttributeEquals(other, ENTITY_GRAPH2, ATTR_DURATION, duration, other.getDuration());

      sum = other.getSum();

      avg = other.getAvg();

      count = other.getCount();

      fails = other.getFails();
   }

}
