package com.dianping.cat.configuration.business.entity;

import static com.dianping.cat.configuration.business.Constants.ATTR_ID;
import static com.dianping.cat.configuration.business.Constants.ENTITY_BUSINESS_ITEM_CONFIG;

import com.dianping.cat.configuration.business.BaseEntity;
import com.dianping.cat.configuration.business.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class BusinessItemConfig extends BaseEntity<BusinessItemConfig> {
   @Setter
   private String id;

   @Setter
   private double viewOrder;

   @Setter
   private String title;

   @Setter
   private boolean showCount;

   @Setter
   private boolean showAvg;

   @Setter
   private boolean showSum;

   @Setter
   private boolean alarm = false;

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

   public boolean getAlarm() {
      return alarm;
   }

   public String getId() {
      return id;
   }

   public boolean getPrivilege() {
      return privilege;
   }

   public boolean getShowAvg() {
      return showAvg;
   }

   public boolean getShowCount() {
      return showCount;
   }

   public boolean getShowSum() {
      return showSum;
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

   public boolean isShowAvg() {
      return showAvg;
   }

   public boolean isShowCount() {
      return showCount;
   }

   public boolean isShowSum() {
      return showSum;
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
