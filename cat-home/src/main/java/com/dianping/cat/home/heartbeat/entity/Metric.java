package com.dianping.cat.home.heartbeat.entity;

import static com.dianping.cat.home.heartbeat.Constants.ATTR_ID;
import static com.dianping.cat.home.heartbeat.Constants.ENTITY_METRIC;

import com.dianping.cat.home.heartbeat.BaseEntity;
import com.dianping.cat.home.heartbeat.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class Metric extends BaseEntity<Metric> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String unit = "1";

   @Getter
   @Setter
   private boolean delta = false;

   @Getter
   @Setter
   private int order;

   @Getter
   @Setter
   private String title;

   @Getter
   @Setter
   private String lable = "MB";

   @Getter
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

   @Tolerate
   public boolean getAlert() {
      return alert;
   }

   @Tolerate
   public boolean getDelta() {
      return delta;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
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
