package com.dianping.cat.home.dependency.graph.entity;

import static com.dianping.cat.home.dependency.graph.Constants.ATTR_ID;
import static com.dianping.cat.home.dependency.graph.Constants.ENTITY_TOPOLOGY_NODE;

import com.dianping.cat.home.dependency.graph.BaseEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TopologyNode extends BaseEntity<TopologyNode> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String type;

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
   private int weight;

   public TopologyNode() {
   }

   public TopologyNode(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTopologyNode(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TopologyNode) {
         TopologyNode _o = (TopologyNode) obj;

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

   @Override
   public void mergeAttributes(TopologyNode other) {
      assertAttributeEquals(other, ENTITY_TOPOLOGY_NODE, ATTR_ID, id, other.getId());

      if (other.getType() != null) {
         type = other.getType();
      }

      status = other.getStatus();

      if (other.getDes() != null) {
         des = other.getDes();
      }

      if (other.getLink() != null) {
         link = other.getLink();
      }

      weight = other.getWeight();
   }

}
