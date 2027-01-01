package com.dianping.cat.home.heartbeat.entity;

import static com.dianping.cat.home.heartbeat.Constants.ATTR_ID;
import static com.dianping.cat.home.heartbeat.Constants.ENTITY_METRIC;

import com.dianping.cat.home.heartbeat.BaseEntity;
import com.dianping.cat.home.heartbeat.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Metric extends BaseEntity<Metric> {
   @Setter
   private String id;

   @Setter
   private String unit = "1";

   @Setter
   private boolean delta = false;

   @Setter
   private int order;

   @Setter
   private String title;

   @Setter
   private String lable = "MB";

   @Setter
   private boolean alert = false;

   public Metric() {
   }

   public Metric(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMetric(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Metric) {
         Metric _o = (Metric) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public boolean getAlert() {
      return alert;
   }

   public boolean getDelta() {
      return delta;
   }

   public String getId() {
      return id;
   }

   public String getLable() {
      return lable;
   }

   public int getOrder() {
      return order;
   }

   public String getTitle() {
      return title;
   }

   public String getUnit() {
      return unit;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public boolean isAlert() {
      return alert;
   }

   public boolean isDelta() {
      return delta;
   }

   @Override
   public void mergeAttributes(Metric other) {
      assertAttributeEquals(other, ENTITY_METRIC, ATTR_ID, id, other.getId());

      if (other.getUnit() != null) {
         unit = other.getUnit();
      }

      delta = other.getDelta();

      order = other.getOrder();

      if (other.getTitle() != null) {
         title = other.getTitle();
      }

      if (other.getLable() != null) {
         lable = other.getLable();
      }

      alert = other.getAlert();
   }

}
