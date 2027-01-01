package com.dianping.cat.home.dependency.graph.entity;

import static com.dianping.cat.home.dependency.graph.Constants.ATTR_KEY;
import static com.dianping.cat.home.dependency.graph.Constants.ENTITY_TOPOLOGY_EDGE;

import com.dianping.cat.home.dependency.graph.BaseEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TopologyEdge extends BaseEntity<TopologyEdge> {
   @Setter
   private String key;

   @Setter
   private String type;

   @Setter
   private String target;

   @Setter
   private boolean opposite;

   @Setter
   private int weight;

   @Setter
   private int status;

   @Setter
   private String des = "";

   @Setter
   private String link = "";

   @Setter
   private String self;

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

   public boolean getDashed() {
      return dashed;
   }

   public String getDes() {
      return des;
   }

   public String getKey() {
      return key;
   }

   public String getLink() {
      return link;
   }

   public boolean getOpposite() {
      return opposite;
   }

   public String getSelf() {
      return self;
   }

   public int getStatus() {
      return status;
   }

   public String getTarget() {
      return target;
   }

   public String getType() {
      return type;
   }

   public int getWeight() {
      return weight;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (key == null ? 0 : key.hashCode());

      return hash;
   }

   public boolean isDashed() {
      return dashed;
   }

   public boolean isOpposite() {
      return opposite;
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
