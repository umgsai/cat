package com.dianping.cat.home.dependency.config.entity;

import static com.dianping.cat.home.dependency.config.Constants.ATTR_KEY;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_EDGE_CONFIG;

import com.dianping.cat.home.dependency.config.BaseEntity;
import com.dianping.cat.home.dependency.config.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class EdgeConfig extends BaseEntity<EdgeConfig> {
   @Getter
   @Setter
   private String key;

   @Getter
   @Setter
   private String type;

   @Getter
   @Setter
   private String from;

   @Getter
   @Setter
   private String to;

   @Getter
   @Setter
   private int warningThreshold;

   @Getter
   @Setter
   private int errorThreshold;

   @Getter
   @Setter
   private double warningResponseTime;

   @Getter
   @Setter
   private double errorResponseTime;

   @Getter
   @Setter
   private int minCountThreshold = 100;

   public EdgeConfig() {
   }

   public EdgeConfig(String key) {
      this.key = key;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitEdgeConfig(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof EdgeConfig) {
         EdgeConfig _o = (EdgeConfig) obj;

         if (!equals(getKey(), _o.getKey())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (key == null ? 0 : key.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(EdgeConfig other) {
      assertAttributeEquals(other, ENTITY_EDGE_CONFIG, ATTR_KEY, key, other.getKey());

      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getFrom() != null) {
         from = other.getFrom();
      }

      if (other.getTo() != null) {
         to = other.getTo();
      }

      warningThreshold = other.getWarningThreshold();

      errorThreshold = other.getErrorThreshold();

      warningResponseTime = other.getWarningResponseTime();

      errorResponseTime = other.getErrorResponseTime();

      minCountThreshold = other.getMinCountThreshold();
   }

}
