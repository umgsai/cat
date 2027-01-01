package com.dianping.cat.configuration.business.entity;

import static com.dianping.cat.configuration.business.Constants.ATTR_ID;
import static com.dianping.cat.configuration.business.Constants.ENTITY_CUSTOM_CONFIG;

import com.dianping.cat.configuration.business.BaseEntity;
import com.dianping.cat.configuration.business.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class CustomConfig extends BaseEntity<CustomConfig> {
   @Setter
   private String id;

   @Setter
   private double viewOrder;

   @Setter
   private String title;

   @Setter
   private boolean alarm = false;

   @Setter
   private boolean privilege = false;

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

   public boolean getAlarm() {
      return alarm;
   }

   public String getId() {
      return id;
   }

   public String getPattern() {
      return pattern;
   }

   public boolean getPrivilege() {
      return privilege;
   }

   public String getTitle() {
      return title;
   }

   public double getViewOrder() {
      return viewOrder;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public boolean isAlarm() {
      return alarm;
   }

   public boolean isPrivilege() {
      return privilege;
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
