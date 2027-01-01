package com.dianping.cat.home.dependency.graph.entity;

import static com.dianping.cat.home.dependency.graph.Constants.ATTR_ID;
import static com.dianping.cat.home.dependency.graph.Constants.ENTITY_TOPOLOGY_NODE;

import com.dianping.cat.home.dependency.graph.BaseEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TopologyNode extends BaseEntity<TopologyNode> {
   @Setter
   private String id;

   @Setter
   private String type;

   @Setter
   private int status;

   @Setter
   private String des = "";

   @Setter
   private String link = "";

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

   public String getDes() {
      return des;
   }

   public String getId() {
      return id;
   }

   public String getLink() {
      return link;
   }

   public int getStatus() {
      return status;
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
