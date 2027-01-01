package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_DURATION;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_GRAPH;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Graph extends BaseEntity<Graph> {
   @Setter
   private int duration;

   @Setter
   private String sum = "";

   @Setter
   private String avg = "";

   @Setter
   private String count = "";

   @Setter
   private String fails = "";

   public Graph() {
   }

   public Graph(int duration) {
      this.duration = duration;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGraph(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Graph) {
         Graph _o = (Graph) obj;

         if (getDuration() != _o.getDuration()) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getAvg() {
      return avg;
   }

   public String getCount() {
      return count;
   }

   public int getDuration() {
      return duration;
   }

   public String getFails() {
      return fails;
   }

   public String getSum() {
      return sum;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + duration;

      return hash;
   }

   @Override
   public void mergeAttributes(Graph other) {
      assertAttributeEquals(other, ENTITY_GRAPH, ATTR_DURATION, duration, other.getDuration());

      sum = other.getSum();

      avg = other.getAvg();

      count = other.getCount();

      fails = other.getFails();
   }

}
