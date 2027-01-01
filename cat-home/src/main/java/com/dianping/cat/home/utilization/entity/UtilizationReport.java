package com.dianping.cat.home.utilization.entity;

import static com.dianping.cat.home.utilization.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.utilization.Constants.ENTITY_UTILIZATION_REPORT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.utilization.BaseEntity;
import com.dianping.cat.home.utilization.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class UtilizationReport extends BaseEntity<UtilizationReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<String, Domain> domains = new LinkedHashMap<String, Domain>();

   public UtilizationReport() {
   }

   public UtilizationReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitUtilizationReport(this);
   }

   public UtilizationReport addDomain(Domain domain) {
      domains.put(domain.getId(), domain);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof UtilizationReport) {
         UtilizationReport _o = (UtilizationReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Domain findDomain(String id) {
      return domains.get(id);
   }

   public Domain findOrCreateDomain(String id) {
      Domain domain = domains.get(id);

      if (domain == null) {
         synchronized (domains) {
            domain = domains.get(id);

            if (domain == null) {
               domain = new Domain(id);
               domains.put(id, domain);
            }
         }
      }

      return domain;
   }

   public String getDomain() {
      return domain;
   }

   public Map<String, Domain> getDomains() {
      return domains;
   }

   public java.util.Date getEndTime() {
      return endTime;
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
   public void mergeAttributes(UtilizationReport other) {
      assertAttributeEquals(other, ENTITY_UTILIZATION_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Domain removeDomain(String id) {
      return domains.remove(id);
   }

}
