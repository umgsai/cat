package com.dianping.cat.consumer.problem.model.entity;

import static com.dianping.cat.consumer.problem.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_PROBLEM_REPORT;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ProblemReport extends BaseEntity<ProblemReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   private Set<String> domainNames = new LinkedHashSet<String>();

   private Set<String> ips = new LinkedHashSet<String>();

   public ProblemReport() {
   }

   public ProblemReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitProblemReport(this);
   }

   public ProblemReport addDomain(String domain) {
      domainNames.add(domain);
      return this;
   }

   public ProblemReport addIp(String ip) {
      ips.add(ip);
      return this;
   }

   public ProblemReport addMachine(Machine machine) {
      machines.put(machine.getIp(), machine);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ProblemReport) {
         ProblemReport _o = (ProblemReport) obj;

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
   public void mergeAttributes(ProblemReport other) {
      assertAttributeEquals(other, ENTITY_PROBLEM_REPORT, ATTR_DOMAIN, domain, other.getDomain());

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
