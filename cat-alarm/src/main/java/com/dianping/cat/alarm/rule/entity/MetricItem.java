package com.dianping.cat.alarm.rule.entity;

import com.dianping.cat.alarm.rule.BaseEntity;
import com.dianping.cat.alarm.rule.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class MetricItem extends BaseEntity<MetricItem> {
   @Setter
   private Boolean monitorCount;

   @Setter
   private Boolean monitorSum;

   @Setter
   private Boolean monitorAvg;

   @Setter
   private String metricItemText;

   @Setter
   private String productText;

   public MetricItem() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMetricItem(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof MetricItem) {
         MetricItem _o = (MetricItem) obj;

         if (!equals(getMonitorCount(), _o.getMonitorCount())) {
            return false;
         }

         if (!equals(getMonitorSum(), _o.getMonitorSum())) {
            return false;
         }

         if (!equals(getMonitorAvg(), _o.getMonitorAvg())) {
            return false;
         }

         if (!equals(getMetricItemText(), _o.getMetricItemText())) {
            return false;
         }

         if (!equals(getProductText(), _o.getProductText())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getMetricItemText() {
      return metricItemText;
   }

   public Boolean getMonitorAvg() {
      return monitorAvg;
   }

   public Boolean getMonitorCount() {
      return monitorCount;
   }

   public Boolean getMonitorSum() {
      return monitorSum;
   }

   public String getProductText() {
      return productText;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (monitorCount == null ? 0 : monitorCount.hashCode());
      hash = hash * 31 + (monitorSum == null ? 0 : monitorSum.hashCode());
      hash = hash * 31 + (monitorAvg == null ? 0 : monitorAvg.hashCode());
      hash = hash * 31 + (metricItemText == null ? 0 : metricItemText.hashCode());
      hash = hash * 31 + (productText == null ? 0 : productText.hashCode());

      return hash;
   }

   public boolean isMonitorAvg() {
      return monitorAvg != null && monitorAvg.booleanValue();
   }

   public boolean isMonitorCount() {
      return monitorCount != null && monitorCount.booleanValue();
   }

   public boolean isMonitorSum() {
      return monitorSum != null && monitorSum.booleanValue();
   }

   @Override
   public void mergeAttributes(MetricItem other) {
      if (other.getMonitorCount() != null) {
         monitorCount = other.getMonitorCount();
      }

      if (other.getMonitorSum() != null) {
         monitorSum = other.getMonitorSum();
      }

      if (other.getMonitorAvg() != null) {
         monitorAvg = other.getMonitorAvg();
      }

      if (other.getMetricItemText() != null) {
         metricItemText = other.getMetricItemText();
      }

      if (other.getProductText() != null) {
         productText = other.getProductText();
      }
   }

}
