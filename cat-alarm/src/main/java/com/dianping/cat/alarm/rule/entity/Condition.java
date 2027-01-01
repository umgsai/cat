package com.dianping.cat.alarm.rule.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.rule.BaseEntity;
import com.dianping.cat.alarm.rule.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Condition extends BaseEntity<Condition> {
   @Setter
   private Integer minute = 3;

   private List<SubCondition> subConditions = new ArrayList<SubCondition>();

   @Setter
   private String title;

   @Setter
   private String alertType = "error";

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

         if (!equals(getMinute(), _o.getMinute())) {
            return false;
         }

         if (!equals(getSubConditions(), _o.getSubConditions())) {
            return false;
         }

         if (!equals(getTitle(), _o.getTitle())) {
            return false;
         }

         if (!equals(getAlertType(), _o.getAlertType())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getAlertType() {
      return alertType;
   }

   public Integer getMinute() {
      return minute;
   }

   public List<SubCondition> getSubConditions() {
      return subConditions;
   }

   public String getTitle() {
      return title;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (minute == null ? 0 : minute.hashCode());
      for (SubCondition e : subConditions) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }

      hash = hash * 31 + (title == null ? 0 : title.hashCode());
      hash = hash * 31 + (alertType == null ? 0 : alertType.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Condition other) {
      if (other.getMinute() != null) {
         minute = other.getMinute();
      }

      if (other.getTitle() != null) {
         title = other.getTitle();
      }

      if (other.getAlertType() != null) {
         alertType = other.getAlertType();
      }
   }

}
