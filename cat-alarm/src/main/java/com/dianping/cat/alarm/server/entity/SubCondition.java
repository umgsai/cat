package com.dianping.cat.alarm.server.entity;

import com.dianping.cat.alarm.server.BaseEntity;
import com.dianping.cat.alarm.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class SubCondition extends BaseEntity<SubCondition> {
   @Setter
   private String type;

   @Setter
   private String value;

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

         if (!equals(getValue(), _o.getValue())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getType() {
      return type;
   }

   public String getValue() {
      return value;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (type == null ? 0 : type.hashCode());
      hash = hash * 31 + (value == null ? 0 : value.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(SubCondition other) {
      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getValue() != null) {
         value = other.getValue();
      }
   }

}
