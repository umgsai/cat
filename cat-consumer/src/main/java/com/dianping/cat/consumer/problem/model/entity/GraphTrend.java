package com.dianping.cat.consumer.problem.model.entity;

import static com.dianping.cat.consumer.problem.model.Constants.ATTR_DURATION;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_GRAPH_TREND;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class GraphTrend extends BaseEntity<GraphTrend> {
   @Setter
   private int duration;

   @Setter
   private String fails;

   public GraphTrend() {
   }

   public GraphTrend(int duration) {
      this.duration = duration;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGraphTrend(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof GraphTrend) {
         GraphTrend _o = (GraphTrend) obj;

         if (getDuration() != _o.getDuration()) {
            return false;
         }

         return true;
      }

      return false;
   }

   public int getDuration() {
      return duration;
   }

   public String getFails() {
      return fails;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + duration;

      return hash;
   }

   @Override
   public void mergeAttributes(GraphTrend other) {
      assertAttributeEquals(other, ENTITY_GRAPH_TREND, ATTR_DURATION, duration, other.getDuration());

      fails = other.getFails();
   }

}
