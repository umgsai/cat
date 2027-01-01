package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_TRANSACTION_REPORT;

import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TransactionReport extends BaseEntity<TransactionReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Set<String> domainNames = new LinkedHashSet<String>();

   private Map<String, Machine> machines = new ConcurrentHashMap<String, Machine>();

   private Set<String> ips = new LinkedHashSet<String>();

   public TransactionReport() {
   }

   public TransactionReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTransactionReport(this);
   }

   public TransactionReport addDomain(String domain) {
      domainNames.add(domain);
      return this;
   }

   public TransactionReport addIp(String ip) {
      ips.add(ip);
      return this;
   }

   public TransactionReport addMachine(Machine machine) {
      machines.put(machine.getIp(), machine);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TransactionReport) {
         TransactionReport _o = (TransactionReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Machine findMachine(String ip) {
      return machines.get(ip);
   }

   public Machine findOrCreateMachine(String ip) {
      Machine machine = machines.get(ip);

      if (machine == null) {
         synchronized (machines) {
            machine = machines.get(ip);

            if (machine == null) {
               machine = new Machine(ip);
               machines.put(ip, machine);
            }
         }
      }

      return machine;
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

   public Map<String, Machine> getMachines() {
      return machines;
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
   public void mergeAttributes(TransactionReport other) {
      assertAttributeEquals(other, ENTITY_TRANSACTION_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Machine removeMachine(String ip) {
      return machines.remove(ip);
   }

}
