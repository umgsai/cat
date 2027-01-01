package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_HEARTBEAT_REPORT;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class HeartbeatReport extends BaseEntity<HeartbeatReport> {
   @Getter
   @Setter
   private String domain;

   @Getter
   @Setter
   private java.util.Date startTime;

   @Getter
   @Setter
   private java.util.Date endTime;

   @Getter
   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   @Getter
   private Set<String> domainNames = new LinkedHashSet<String>();

   @Getter
   private Set<String> ips = new LinkedHashSet<String>();

   public HeartbeatReport() {
   }

   public HeartbeatReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitHeartbeatReport(this);
   }

   public HeartbeatReport addDomain(String domain) {
      domainNames.add(domain);
      return this;
   }

   public HeartbeatReport addIp(String ip) {
      ips.add(ip);
      return this;
   }

   public HeartbeatReport addMachine(Machine machine) {
      machines.put(machine.getIp(), machine);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof HeartbeatReport) {
         HeartbeatReport _o = (HeartbeatReport) obj;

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

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(HeartbeatReport other) {
      assertAttributeEquals(other, ENTITY_HEARTBEAT_REPORT, ATTR_DOMAIN, domain, other.getDomain());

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
