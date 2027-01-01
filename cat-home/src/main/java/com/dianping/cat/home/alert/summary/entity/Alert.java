package com.dianping.cat.home.alert.summary.entity;

import com.dianping.cat.home.alert.summary.BaseEntity;
import com.dianping.cat.home.alert.summary.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Alert extends BaseEntity<Alert> {
   @Setter
   private java.util.Date alertTime;

   @Setter
   private String type;

   @Setter
   private String metric;

   @Setter
   private String context;

   @Setter
   private String domain;

   @Setter
   private Integer count;

   public Alert() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitAlert(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Alert) {
         Alert _o = (Alert) obj;

         if (!equals(getAlertTime(), _o.getAlertTime())) {
            return false;
         }

         if (!equals(getType(), _o.getType())) {
            return false;
         }

         if (!equals(getMetric(), _o.getMetric())) {
            return false;
         }

         if (!equals(getContext(), _o.getContext())) {
            return false;
         }

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         if (!equals(getCount(), _o.getCount())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public java.util.Date getAlertTime() {
      return alertTime;
   }

   public String getContext() {
      return context;
   }

   public Integer getCount() {
      return count;
   }

   public String getDomain() {
      return domain;
   }

   public String getMetric() {
      return metric;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (alertTime == null ? 0 : alertTime.hashCode());
      hash = hash * 31 + (type == null ? 0 : type.hashCode());
      hash = hash * 31 + (metric == null ? 0 : metric.hashCode());
      hash = hash * 31 + (context == null ? 0 : context.hashCode());
      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());
      hash = hash * 31 + (count == null ? 0 : count.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Alert other) {
      if (other.getAlertTime() != null) {
         alertTime = other.getAlertTime();
      }

      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getMetric() != null) {
         metric = other.getMetric();
      }

      if (other.getContext() != null) {
         context = other.getContext();
      }

      if (other.getDomain() != null) {
         domain = other.getDomain();
      }

      if (other.getCount() != null) {
         count = other.getCount();
      }
   }

}
