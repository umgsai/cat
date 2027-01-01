package com.dianping.cat.home.dependency.graph.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.dependency.graph.BaseEntity;
import com.dianping.cat.home.dependency.graph.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TopologyGraph extends BaseEntity<TopologyGraph> {
   @Setter
   private String id;

   @Setter
   private String type;

   @Setter
   private int status;

   @Setter
   private String des;

   private Map<String, TopologyNode> nodes = new LinkedHashMap<String, TopologyNode>();

   private Map<String, TopologyEdge> edges = new LinkedHashMap<String, TopologyEdge>();

   public TopologyGraph() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTopologyGraph(this);
   }

   public TopologyGraph addTopologyEdge(TopologyEdge topologyEdge) {
      edges.put(topologyEdge.getKey(), topologyEdge);
      return this;
   }

   public TopologyGraph addTopologyNode(TopologyNode topologyNode) {
      nodes.put(topologyNode.getId(), topologyNode);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TopologyGraph) {
         TopologyGraph _o = (TopologyGraph) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getType(), _o.getType())) {
            return false;
         }

         if (getStatus() != _o.getStatus()) {
            return false;
         }

         if (!equals(getDes(), _o.getDes())) {
            return false;
         }

         if (!equals(getNodes(), _o.getNodes())) {
            return false;
         }

         if (!equals(getEdges(), _o.getEdges())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public TopologyEdge findTopologyEdge(String key) {
      return edges.get(key);
   }

   public TopologyNode findTopologyNode(String id) {
      return nodes.get(id);
   }

   public TopologyEdge findOrCreateTopologyEdge(String key) {
      TopologyEdge topologyEdge = edges.get(key);

      if (topologyEdge == null) {
         synchronized (edges) {
            topologyEdge = edges.get(key);

            if (topologyEdge == null) {
               topologyEdge = new TopologyEdge(key);
               edges.put(key, topologyEdge);
            }
         }
      }

      return topologyEdge;
   }

   public TopologyNode findOrCreateTopologyNode(String id) {
      TopologyNode topologyNode = nodes.get(id);

      if (topologyNode == null) {
         synchronized (nodes) {
            topologyNode = nodes.get(id);

            if (topologyNode == null) {
               topologyNode = new TopologyNode(id);
               nodes.put(id, topologyNode);
            }
         }
      }

      return topologyNode;
   }

   public String getDes() {
      return des;
   }

   public Map<String, TopologyEdge> getEdges() {
      return edges;
   }

   public String getId() {
      return id;
   }

   public Map<String, TopologyNode> getNodes() {
      return nodes;
   }

   public int getStatus() {
      return status;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (type == null ? 0 : type.hashCode());
      hash = hash * 31 + status;
      hash = hash * 31 + (des == null ? 0 : des.hashCode());
      hash = hash * 31 + (nodes == null ? 0 : nodes.hashCode());
      hash = hash * 31 + (edges == null ? 0 : edges.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(TopologyGraph other) {
      if (other.getId() != null) {
         id = other.getId();
      }

      if (other.getType() != null) {
         type = other.getType();
      }

      status = other.getStatus();

      if (other.getDes() != null) {
         des = other.getDes();
      }
   }

   public TopologyEdge removeTopologyEdge(String key) {
      return edges.remove(key);
   }

   public TopologyNode removeTopologyNode(String id) {
      return nodes.remove(id);
   }

}
