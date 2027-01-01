package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_STATE_REPORT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StateReport extends BaseEntity<StateReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   public StateReport() {
   }

   public StateReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStateReport(this);
   }

   public StateReport addMachine(Machine machine) {
      machines.put(machine.getIp(), machine);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StateReport) {
         StateReport _o = (StateReport) obj;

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

   public java.util.Date getEndTime() {
      return endTime;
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
   public void mergeAttributes(StateReport other) {
      assertAttributeEquals(other, ENTITY_STATE_REPORT, ATTR_DOMAIN, domain, other.getDomain());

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
