package com.dianping.cat.home.dependency.config.entity;

import static com.dianping.cat.home.dependency.config.Constants.ATTR_TYPE;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_NODE_CONFIG;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class NodeConfig extends BaseEntity<NodeConfig> {
   @Setter
   private String type;

   @Setter
   private Integer defaultWarningThreshold;

   @Setter
   private Integer defaultErrorThreshold;

   @Setter
   private Double defaultWarningResponseTime;

   @Setter
   private Double defaultErrorResponseTime;

   private Map<String, DomainConfig> domainConfigs = new LinkedHashMap<String, DomainConfig>();

   @Setter
   private int defaultMinCountThreshold = 100;

   public NodeConfig() {
   }

   public NodeConfig(String type) {
      this.type = type;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitNodeConfig(this);
   }

   public NodeConfig addDomainConfig(DomainConfig domainConfig) {
      domainConfigs.put(domainConfig.getId(), domainConfig);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof NodeConfig) {
         NodeConfig _o = (NodeConfig) obj;

         if (!equals(getType(), _o.getType())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public DomainConfig findDomainConfig(String id) {
      return domainConfigs.get(id);
   }

   public DomainConfig findOrCreateDomainConfig(String id) {
      DomainConfig domainConfig = domainConfigs.get(id);

      if (domainConfig == null) {
         synchronized (domainConfigs) {
            domainConfig = domainConfigs.get(id);

            if (domainConfig == null) {
               domainConfig = new DomainConfig(id);
               domainConfigs.put(id, domainConfig);
            }
         }
      }

      return domainConfig;
   }

   public Double getDefaultErrorResponseTime() {
      return defaultErrorResponseTime;
   }

   public Integer getDefaultErrorThreshold() {
      return defaultErrorThreshold;
   }

   public int getDefaultMinCountThreshold() {
      return defaultMinCountThreshold;
   }

   public Double getDefaultWarningResponseTime() {
      return defaultWarningResponseTime;
   }

   public Integer getDefaultWarningThreshold() {
      return defaultWarningThreshold;
   }

   public Map<String, DomainConfig> getDomainConfigs() {
      return domainConfigs;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (type == null ? 0 : type.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(NodeConfig other) {
      assertAttributeEquals(other, ENTITY_NODE_CONFIG, ATTR_TYPE, type, other.getType());

      if (other.getDefaultWarningThreshold() != null) {
         defaultWarningThreshold = other.getDefaultWarningThreshold();
      }

      if (other.getDefaultErrorThreshold() != null) {
         defaultErrorThreshold = other.getDefaultErrorThreshold();
      }

      if (other.getDefaultWarningResponseTime() != null) {
         defaultWarningResponseTime = other.getDefaultWarningResponseTime();
      }

      if (other.getDefaultErrorResponseTime() != null) {
         defaultErrorResponseTime = other.getDefaultErrorResponseTime();
      }

      defaultMinCountThreshold = other.getDefaultMinCountThreshold();
   }

   public DomainConfig removeDomainConfig(String id) {
      return domainConfigs.remove(id);
   }

}
