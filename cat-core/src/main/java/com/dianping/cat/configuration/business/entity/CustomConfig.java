package com.dianping.cat.configuration.business.entity;

import static com.dianping.cat.configuration.business.Constants.ATTR_ID;
import static com.dianping.cat.configuration.business.Constants.ENTITY_CUSTOM_CONFIG;

import com.dianping.cat.configuration.business.BaseEntity;
import com.dianping.cat.configuration.business.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class CustomConfig extends BaseEntity<CustomConfig> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private double viewOrder;

   @Getter
   @Setter
   private String title;

   @Getter
   @Setter
   private boolean alarm = false;

   @Getter
   @Setter
   private boolean privilege = false;

   @Getter
   @Setter
   private String pattern;

   public CustomConfig() {
   }

   public CustomConfig(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitCustomConfig(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof CustomConfig) {
         CustomConfig _o = (CustomConfig) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Tolerate
   public boolean getAlarm() {
      return alarm;
   }

   @Tolerate
   public boolean getPrivilege() {
      return privilege;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(CustomConfig other) {
      assertAttributeEquals(other, ENTITY_CUSTOM_CONFIG, ATTR_ID, id, other.getId());

      viewOrder = other.getViewOrder();

      if (other.getTitle() != null) {
         title = other.getTitle();
      }

      alarm = other.getAlarm();

      privilege = other.getPrivilege();
   }

}
