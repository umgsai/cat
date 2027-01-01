package com.dianping.cat.alarm.server.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.server.BaseEntity;
import com.dianping.cat.alarm.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Condition extends BaseEntity<Condition> {
   @Setter
   private String interval;

   @Setter
   private int duration;

   @Setter
   private String alertType;

   private List<SubCondition> subConditions = new ArrayList<SubCondition>();

   public Condition() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitCondition(this);
   }

   public Condition addSubCondition(SubCondition subCondition) {
      subConditions.add(subCondition);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Condition) {
         Condition _o = (Condition) obj;

         if (!equals(getInterval(), _o.getInterval())) {
            return false;
         }

         if (getDuration() != _o.getDuration()) {
            return false;
         }

         if (!equals(getAlertType(), _o.getAlertType())) {
            return false;
         }

         if (!equals(getSubConditions(), _o.getSubConditions())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getAlertType() {
      return alertType;
   }

   public int getDuration() {
      return duration;
   }

   public String getInterval() {
      return interval;
   }

   public List<SubCondition> getSubConditions() {
      return subConditions;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (interval == null ? 0 : interval.hashCode());
      hash = hash * 31 + duration;
      hash = hash * 31 + (alertType == null ? 0 : alertType.hashCode());
      for (SubCondition e : subConditions) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(Condition other) {
      if (other.getInterval() != null) {
         interval = other.getInterval();
      }

      duration = other.getDuration();

      if (other.getAlertType() != null) {
         alertType = other.getAlertType();
      }
   }

}
