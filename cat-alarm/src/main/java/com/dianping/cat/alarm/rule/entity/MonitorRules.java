package com.dianping.cat.alarm.rule.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.alarm.rule.BaseEntity;
import com.dianping.cat.alarm.rule.IVisitor;

public class MonitorRules extends BaseEntity<MonitorRules> {
   private Map<String, Rule> rules = new LinkedHashMap<String, Rule>();

   public MonitorRules() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMonitorRules(this);
   }

   public MonitorRules addRule(Rule rule) {
      rules.put(rule.getId(), rule);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof MonitorRules) {
         MonitorRules _o = (MonitorRules) obj;

         if (!equals(getRules(), _o.getRules())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Rule findRule(String id) {
      return rules.get(id);
   }

   public Rule findOrCreateRule(String id) {
      Rule rule = rules.get(id);

      if (rule == null) {
         synchronized (rules) {
            rule = rules.get(id);

            if (rule == null) {
               rule = new Rule(id);
               rules.put(id, rule);
            }
         }
      }

      return rule;
   }

   public Map<String, Rule> getRules() {
      return rules;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (rules == null ? 0 : rules.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(MonitorRules other) {
   }

   public Rule removeRule(String id) {
      return rules.remove(id);
   }

}
