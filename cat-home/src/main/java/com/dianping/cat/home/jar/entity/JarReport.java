package com.dianping.cat.home.jar.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.jar.BaseEntity;
import com.dianping.cat.home.jar.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class JarReport extends BaseEntity<JarReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<String, Domain> domains = new LinkedHashMap<String, Domain>();

   public JarReport() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitJarReport(this);
   }

   public JarReport addDomain(Domain domain) {
      domains.put(domain.getId(), domain);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof JarReport) {
         JarReport _o = (JarReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         if (!equals(getStartTime(), _o.getStartTime())) {
            return false;
         }

         if (!equals(getEndTime(), _o.getEndTime())) {
            return false;
         }

         if (!equals(getDomains(), _o.getDomains())) {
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
      hash = hash * 31 + (startTime == null ? 0 : startTime.hashCode());
      hash = hash * 31 + (endTime == null ? 0 : endTime.hashCode());
      hash = hash * 31 + (domains == null ? 0 : domains.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(JarReport other) {
      if (other.getDomain() != null) {
         domain = other.getDomain();
      }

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
