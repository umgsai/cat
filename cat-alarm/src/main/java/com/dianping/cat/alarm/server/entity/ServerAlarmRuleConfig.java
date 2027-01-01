package com.dianping.cat.alarm.server.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.server.BaseEntity;
import com.dianping.cat.alarm.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class ServerAlarmRuleConfig extends BaseEntity<ServerAlarmRuleConfig> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private List<Rule> rules = new ArrayList<Rule>();

   public ServerAlarmRuleConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServerAlarmRuleConfig(this);
   }

   public ServerAlarmRuleConfig addRule(Rule rule) {
      rules.add(rule);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ServerAlarmRuleConfig) {
         ServerAlarmRuleConfig _o = (ServerAlarmRuleConfig) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getRules(), _o.getRules())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   public List<Rule> getRules() {
      return rules;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      for (Rule e : rules) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(ServerAlarmRuleConfig other) {
      if (other.getId() != null) {
         id = other.getId();
      }
   }

}
