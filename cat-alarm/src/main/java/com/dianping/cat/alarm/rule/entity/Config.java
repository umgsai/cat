package com.dianping.cat.alarm.rule.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.rule.BaseEntity;
import com.dianping.cat.alarm.rule.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Config extends BaseEntity<Config> {
   @Setter
   private String starttime;

   @Setter
   private String endtime;

   private List<Condition> conditions = new ArrayList<Condition>();

   public Config() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitConfig(this);
   }

   public Config addCondition(Condition condition) {
      conditions.add(condition);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Config) {
         Config _o = (Config) obj;

         if (!equals(getStarttime(), _o.getStarttime())) {
            return false;
         }

         if (!equals(getEndtime(), _o.getEndtime())) {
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

   public String getEndtime() {
      return endtime;
   }

   public String getStarttime() {
      return starttime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (starttime == null ? 0 : starttime.hashCode());
      hash = hash * 31 + (endtime == null ? 0 : endtime.hashCode());
      for (Condition e : conditions) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(Config other) {
      if (other.getStarttime() != null) {
         starttime = other.getStarttime();
      }

      if (other.getEndtime() != null) {
         endtime = other.getEndtime();
      }
   }

}
