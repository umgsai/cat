package com.dianping.cat.consumer.top.model.entity;

import static com.dianping.cat.consumer.top.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.top.model.Constants.ENTITY_TOP_REPORT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.top.model.BaseEntity;
import com.dianping.cat.consumer.top.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TopReport extends BaseEntity<TopReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<String, Domain> domains = new LinkedHashMap<String, Domain>();

   public TopReport() {
   }

   public TopReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTopReport(this);
   }

   public TopReport addDomain(Domain domain) {
      domains.put(domain.getName(), domain);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TopReport) {
         TopReport _o = (TopReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Domain findDomain(String name) {
      return domains.get(name);
   }

   public Domain findOrCreateDomain(String name) {
      Domain domain = domains.get(name);

      if (domain == null) {
         synchronized (domains) {
            domain = domains.get(name);

            if (domain == null) {
               domain = new Domain(name);
               domains.put(name, domain);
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
   public void mergeAttributes(TopReport other) {
      assertAttributeEquals(other, ENTITY_TOP_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Domain removeDomain(String name) {
      return domains.remove(name);
   }

}
