package com.dianping.cat.alarm.rule.entity;

import static com.dianping.cat.alarm.rule.Constants.ATTR_ID;
import static com.dianping.cat.alarm.rule.Constants.ENTITY_RULE;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.alarm.rule.BaseEntity;
import com.dianping.cat.alarm.rule.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Rule extends BaseEntity<Rule> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private Boolean available;

   @Getter
   private List<MetricItem> metricItems = new ArrayList<MetricItem>();

   @Getter
   private List<Config> configs = new ArrayList<Config>();

   @Getter
   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public Rule() {
   }

   public Rule(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRule(this);
   }

   public Rule addConfig(Config config) {
      configs.add(config);
      return this;
   }

   public Rule addMetricItem(MetricItem metricItem) {
      metricItems.add(metricItem);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Rule) {
         Rule _o = (Rule) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getDynamicAttribute(String name) {
      return dynamicAttributes.get(name);
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public boolean isAvailable() {
      return available != null && available.booleanValue();
   }

   @Override
   public void mergeAttributes(Rule other) {
      assertAttributeEquals(other, ENTITY_RULE, ATTR_ID, id, other.getId());

      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

      if (other.getAvailable() != null) {
         available = other.getAvailable();
      }
   }

   public void setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
   }

}
