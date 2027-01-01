package com.dianping.cat.home.dependency.config.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

public class TopologyGraphConfig extends BaseEntity<TopologyGraphConfig> {
   private Map<String, NodeConfig> nodeConfigs = new LinkedHashMap<String, NodeConfig>();

   private Map<String, EdgeConfig> edgeConfigs = new LinkedHashMap<String, EdgeConfig>();

   public TopologyGraphConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTopologyGraphConfig(this);
   }

   public TopologyGraphConfig addEdgeConfig(EdgeConfig edgeConfig) {
      edgeConfigs.put(edgeConfig.getKey(), edgeConfig);
      return this;
   }

   public TopologyGraphConfig addNodeConfig(NodeConfig nodeConfig) {
      nodeConfigs.put(nodeConfig.getType(), nodeConfig);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TopologyGraphConfig) {
         TopologyGraphConfig _o = (TopologyGraphConfig) obj;

         if (!equals(getNodeConfigs(), _o.getNodeConfigs())) {
            return false;
         }

         if (!equals(getEdgeConfigs(), _o.getEdgeConfigs())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public EdgeConfig findEdgeConfig(String key) {
      return edgeConfigs.get(key);
   }

   public NodeConfig findNodeConfig(String type) {
      return nodeConfigs.get(type);
   }

   public EdgeConfig findOrCreateEdgeConfig(String key) {
      EdgeConfig edgeConfig = edgeConfigs.get(key);

      if (edgeConfig == null) {
         synchronized (edgeConfigs) {
            edgeConfig = edgeConfigs.get(key);

            if (edgeConfig == null) {
               edgeConfig = new EdgeConfig(key);
               edgeConfigs.put(key, edgeConfig);
            }
         }
      }

      return edgeConfig;
   }

   public NodeConfig findOrCreateNodeConfig(String type) {
      NodeConfig nodeConfig = nodeConfigs.get(type);

      if (nodeConfig == null) {
         synchronized (nodeConfigs) {
            nodeConfig = nodeConfigs.get(type);

            if (nodeConfig == null) {
               nodeConfig = new NodeConfig(type);
               nodeConfigs.put(type, nodeConfig);
            }
         }
      }

      return nodeConfig;
   }

   public Map<String, EdgeConfig> getEdgeConfigs() {
      return edgeConfigs;
   }

   public Map<String, NodeConfig> getNodeConfigs() {
      return nodeConfigs;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (nodeConfigs == null ? 0 : nodeConfigs.hashCode());
      hash = hash * 31 + (edgeConfigs == null ? 0 : edgeConfigs.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(TopologyGraphConfig other) {
   }

   public EdgeConfig removeEdgeConfig(String key) {
      return edgeConfigs.remove(key);
   }

   public NodeConfig removeNodeConfig(String type) {
      return nodeConfigs.remove(type);
   }

}
