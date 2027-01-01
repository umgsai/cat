package com.dianping.cat.home.heavy.entity;

import static com.dianping.cat.home.heavy.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.heavy.Constants.ENTITY_HEAVY_REPORT;

import com.dianping.cat.home.heavy.BaseEntity;
import com.dianping.cat.home.heavy.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class HeavyReport extends BaseEntity<HeavyReport> {
   @Setter
   private String m_domain;

   @Setter
   private java.util.Date m_startTime;

   @Setter
   private java.util.Date m_endTime;

   @Setter
   private HeavySql m_heavySql;

   @Setter
   private HeavyCall m_heavyCall;

   @Setter
   private HeavyCache m_heavyCache;

   public HeavyReport() {
   }

   public HeavyReport(String domain) {
      m_domain = domain;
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
      return m_domain;
   }

   public java.util.Date getEndTime() {
      return m_endTime;
   }

   public HeavyCache getHeavyCache() {
      return m_heavyCache;
   }

   public HeavyCall getHeavyCall() {
      return m_heavyCall;
   }

   public HeavySql getHeavySql() {
      return m_heavySql;
   }

   public java.util.Date getStartTime() {
      return m_startTime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_domain == null ? 0 : m_domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(HeavyReport other) {
      assertAttributeEquals(other, ENTITY_HEAVY_REPORT, ATTR_DOMAIN, m_domain, other.getDomain());

      if (other.getStartTime() != null) {
         m_startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         m_endTime = other.getEndTime();
      }
   }

}
