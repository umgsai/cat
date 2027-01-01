package com.dianping.cat.alarm.rule.entity;

import com.dianping.cat.alarm.rule.BaseEntity;
import com.dianping.cat.alarm.rule.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class SubCondition extends BaseEntity<SubCondition> {
   @Setter
   private String type;

   @Setter
   private String text;

   public SubCondition() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSubCondition(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof SubCondition) {
         SubCondition _o = (SubCondition) obj;

         if (!equals(getType(), _o.getType())) {
            return false;
         }

         if (!equals(getText(), _o.getText())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getText() {
      return text;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (type == null ? 0 : type.hashCode());
      hash = hash * 31 + (text == null ? 0 : text.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(SubCondition other) {
      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getText() != null) {
         text = other.getText();
      }
   }

}
