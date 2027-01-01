package com.dianping.cat.alarm.server.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.server.BaseEntity;
import com.dianping.cat.alarm.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Rule extends BaseEntity<Rule> {
   @Setter
   private String startTime;

   @Setter
   private String endTime;

   private List<Condition> conditions = new ArrayList<Condition>();

   public Rule() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRule(this);
   }

   public Rule addCondition(Condition condition) {
      conditions.add(condition);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Rule) {
         Rule _o = (Rule) obj;

         if (!equals(getStartTime(), _o.getStartTime())) {
            return false;
         }

         if (!equals(getEndTime(), _o.getEndTime())) {
            return false;
         }

         if (!equals(getConditions(), _o.getConditions())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public List<Condition> getConditions() {
      return conditions;
   }

   public String getEndTime() {
      return endTime;
   }

   public String getStartTime() {
      return startTime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (startTime == null ? 0 : startTime.hashCode());
      hash = hash * 31 + (endTime == null ? 0 : endTime.hashCode());
      for (Condition e : conditions) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(Rule other) {
      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

}
