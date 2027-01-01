package com.dianping.cat.home.dependency.graph.entity;

import static com.dianping.cat.home.dependency.graph.Constants.ATTR_KEY;
import static com.dianping.cat.home.dependency.graph.Constants.ENTITY_TOPOLOGY_EDGE;

import com.dianping.cat.home.dependency.graph.BaseEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class TopologyEdge extends BaseEntity<TopologyEdge> {
   @Getter
   @Setter
   private String key;

   @Getter
   @Setter
   private String type;

   @Getter
   @Setter
   private String target;

   @Getter
   @Setter
   private boolean opposite;

   @Getter
   @Setter
   private int weight;

   @Getter
   @Setter
   private int status;

   @Getter
   @Setter
   private String des = "";

   @Getter
   @Setter
   private String link = "";

   @Getter
   @Setter
   private String self;

   @Getter
   @Setter
   private boolean dashed = false;

   public TopologyEdge() {
   }

   public TopologyEdge(String key) {
      this.key = key;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTopologyEdge(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TopologyEdge) {
         TopologyEdge _o = (TopologyEdge) obj;

         if (!equals(getKey(), _o.getKey())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Tolerate
   public boolean getDashed() {
      return dashed;
   }

   @Tolerate
   public boolean getOpposite() {
      return opposite;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (key == null ? 0 : key.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(TopologyEdge other) {
      assertAttributeEquals(other, ENTITY_TOPOLOGY_EDGE, ATTR_KEY, key, other.getKey());

      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getTarget() != null) {
         target = other.getTarget();
      }

      opposite = other.getOpposite();

      weight = other.getWeight();

      status = other.getStatus();

      if (other.getDes() != null) {
         des = other.getDes();
      }

      if (other.getLink() != null) {
         link = other.getLink();
      }

      if (other.getSelf() != null) {
         self = other.getSelf();
      }

      dashed = other.getDashed();
   }

}
