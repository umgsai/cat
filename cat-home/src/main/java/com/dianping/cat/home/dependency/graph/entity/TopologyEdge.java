package com.dianping.cat.home.dependency.graph.entity;

import static com.dianping.cat.home.dependency.graph.Constants.ATTR_KEY;
import static com.dianping.cat.home.dependency.graph.Constants.ENTITY_TOPOLOGY_EDGE;

import com.dianping.cat.home.dependency.graph.BaseEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class TopologyEdge extends BaseEntity<TopologyEdge> {
   @Setter
   private String m_key;

   @Setter
   private String m_type;

   @Setter
   private String m_target;

   @Setter
   private boolean m_opposite;

   @Setter
   private int m_weight;

   @Setter
   private int m_status;

   @Setter
   private String m_des = "";

   @Setter
   private String m_link = "";

   @Setter
   private String m_self;

   @Setter
   private boolean m_dashed = false;

   public TopologyEdge() {
   }

   public TopologyEdge(String key) {
      m_key = key;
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
      return m_dashed;
   }

   public String getDes() {
      return m_des;
   }

   public String getKey() {
      return m_key;
   }

   public String getLink() {
      return m_link;
   }

   public boolean getOpposite() {
      return m_opposite;
   }

   public String getSelf() {
      return m_self;
   }

   public int getStatus() {
      return m_status;
   }

   public String getTarget() {
      return m_target;
   }

   public String getType() {
      return m_type;
   }

   public int getWeight() {
      return m_weight;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_key == null ? 0 : m_key.hashCode());

      return hash;
   }

   public boolean isDashed() {
      return m_dashed;
   }

   public boolean isOpposite() {
      return m_opposite;
   }

   @Override
   public void mergeAttributes(TopologyEdge other) {
      assertAttributeEquals(other, ENTITY_TOPOLOGY_EDGE, ATTR_KEY, m_key, other.getKey());

      if (other.getType() != null) {
         m_type = other.getType();
      }

      if (other.getTarget() != null) {
         m_target = other.getTarget();
      }

      m_opposite = other.getOpposite();

      m_weight = other.getWeight();

      m_status = other.getStatus();

      if (other.getDes() != null) {
         m_des = other.getDes();
      }

      if (other.getLink() != null) {
         m_link = other.getLink();
      }

      if (other.getSelf() != null) {
         m_self = other.getSelf();
      }

      m_dashed = other.getDashed();
   }

}
