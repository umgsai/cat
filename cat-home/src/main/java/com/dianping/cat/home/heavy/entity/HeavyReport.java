package com.dianping.cat.home.heavy.entity;

import static com.dianping.cat.home.heavy.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.heavy.Constants.ENTITY_HEAVY_REPORT;

import com.dianping.cat.home.heavy.BaseEntity;
import com.dianping.cat.home.heavy.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class HeavyReport extends BaseEntity<HeavyReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   @Setter
   private HeavySql heavySql;

   @Setter
   private HeavyCall heavyCall;

   @Setter
   private HeavyCache heavyCache;

   public HeavyReport() {
   }

   public HeavyReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitHeavyReport(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof HeavyReport) {
         HeavyReport _o = (HeavyReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getDomain() {
      return domain;
   }

   public java.util.Date getEndTime() {
      return endTime;
   }

   public HeavyCache getHeavyCache() {
      return heavyCache;
   }

   public HeavyCall getHeavyCall() {
      return heavyCall;
   }

   public HeavySql getHeavySql() {
      return heavySql;
   }

   public java.util.Date getStartTime() {
      return startTime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(HeavyReport other) {
      assertAttributeEquals(other, ENTITY_HEAVY_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

}
