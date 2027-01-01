package com.dianping.cat.configuration.business.entity;

import static com.dianping.cat.configuration.business.Constants.ATTR_ID;
import static com.dianping.cat.configuration.business.Constants.ENTITY_BUSINESS_ITEM_CONFIG;

import com.dianping.cat.configuration.business.BaseEntity;
import com.dianping.cat.configuration.business.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class BusinessItemConfig extends BaseEntity<BusinessItemConfig> {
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
   private boolean showCount;

   @Getter
   @Setter
   private boolean showAvg;

   @Getter
   @Setter
   private boolean showSum;

   @Getter
   @Setter
   private boolean alarm = false;

   @Getter
   @Setter
   private boolean privilege = false;

   public BusinessItemConfig() {
   }

   public BusinessItemConfig(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitBusinessItemConfig(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof BusinessItemConfig) {
         BusinessItemConfig _o = (BusinessItemConfig) obj;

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

   @Tolerate
   public boolean getShowAvg() {
      return showAvg;
   }

   @Tolerate
   public boolean getShowCount() {
      return showCount;
   }

   @Tolerate
   public boolean getShowSum() {
      return showSum;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(BusinessItemConfig other) {
      assertAttributeEquals(other, ENTITY_BUSINESS_ITEM_CONFIG, ATTR_ID, id, other.getId());

      viewOrder = other.getViewOrder();

      if (other.getTitle() != null) {
         title = other.getTitle();
      }

      showCount = other.getShowCount();

      showAvg = other.getShowAvg();

      showSum = other.getShowSum();

      alarm = other.getAlarm();

      privilege = other.getPrivilege();
   }

}
