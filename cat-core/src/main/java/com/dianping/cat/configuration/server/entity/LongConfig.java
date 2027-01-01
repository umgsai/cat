package com.dianping.cat.configuration.server.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class LongConfig extends BaseEntity<LongConfig> {
   @Setter
   private int defaultUrlThreshold = 1000;

   @Setter
   private int defaultSqlThreshold = 100;

   private Map<String, Domain> domains = new LinkedHashMap<String, Domain>();

   @Setter
   private int defaultServiceThreshold = 50;

   public LongConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitLongConfig(this);
   }

   public LongConfig addDomain(Domain domain) {
      domains.put(domain.getName(), domain);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof LongConfig) {
         LongConfig _o = (LongConfig) obj;

         if (getDefaultUrlThreshold() != _o.getDefaultUrlThreshold()) {
            return false;
         }

         if (getDefaultSqlThreshold() != _o.getDefaultSqlThreshold()) {
            return false;
         }

         if (!equals(getDomains(), _o.getDomains())) {
            return false;
         }

         if (getDefaultServiceThreshold() != _o.getDefaultServiceThreshold()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Domain findDomain(String name) {
      return domains.get(name);
   }

   public int getDefaultServiceThreshold() {
      return defaultServiceThreshold;
   }

   public int getDefaultSqlThreshold() {
      return defaultSqlThreshold;
   }

   public int getDefaultUrlThreshold() {
      return defaultUrlThreshold;
   }

   public Map<String, Domain> getDomains() {
      return domains;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + defaultUrlThreshold;
      hash = hash * 31 + defaultSqlThreshold;
      hash = hash * 31 + (domains == null ? 0 : domains.hashCode());
      hash = hash * 31 + defaultServiceThreshold;

      return hash;
   }

   @Override
   public void mergeAttributes(LongConfig other) {
      defaultUrlThreshold = other.getDefaultUrlThreshold();

      defaultSqlThreshold = other.getDefaultSqlThreshold();

      defaultServiceThreshold = other.getDefaultServiceThreshold();
   }

   public Domain removeDomain(String name) {
      return domains.remove(name);
   }

}
