package com.dianping.cat.consumer.cross.model.entity;

import static com.dianping.cat.consumer.cross.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.cross.model.Constants.ENTITY_CROSS_REPORT;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.cross.model.BaseEntity;
import com.dianping.cat.consumer.cross.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class CrossReport extends BaseEntity<CrossReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Set<String> domainNames = new LinkedHashSet<String>();

   private Set<String> ips = new LinkedHashSet<String>();

   private Map<String, Local> locals = new LinkedHashMap<String, Local>();

   public CrossReport() {
   }

   public CrossReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitCrossReport(this);
   }

   public CrossReport addDomain(String domain) {
      domainNames.add(domain);
      return this;
   }

   public CrossReport addIp(String ip) {
      ips.add(ip);
      return this;
   }

   public CrossReport addLocal(Local local) {
      locals.put(local.getId(), local);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof CrossReport) {
         CrossReport _o = (CrossReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Local findLocal(String id) {
      return locals.get(id);
   }

   public Local findOrCreateLocal(String id) {
      Local local = locals.get(id);

      if (local == null) {
         synchronized (locals) {
            local = locals.get(id);

            if (local == null) {
               local = new Local(id);
               locals.put(id, local);
            }
         }
      }

      return local;
   }

   public String getDomain() {
      return domain;
   }

   public Set<String> getDomainNames() {
      return domainNames;
   }

   public java.util.Date getEndTime() {
      return endTime;
   }

   public Set<String> getIps() {
      return ips;
   }

   public Map<String, Local> getLocals() {
      return locals;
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
   public void mergeAttributes(CrossReport other) {
      assertAttributeEquals(other, ENTITY_CROSS_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Local removeLocal(String id) {
      return locals.remove(id);
   }

}
