package com.dianping.cat.home.utilization.entity;

import static com.dianping.cat.home.utilization.Constants.ATTR_ID;
import static com.dianping.cat.home.utilization.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.utilization.BaseEntity;
import com.dianping.cat.home.utilization.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Domain extends BaseEntity<Domain> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private int machineNumber;

   @Getter
   @Setter
   private String cmdbId;

   @Getter
   private Map<String, MachineState> machineStates = new LinkedHashMap<String, MachineState>();

   @Getter
   private Map<String, ApplicationState> applicationStates = new LinkedHashMap<String, ApplicationState>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addApplicationState(ApplicationState applicationState) {
      applicationStates.put(applicationState.getId(), applicationState);
      return this;
   }

   public Domain addMachineState(MachineState machineState) {
      machineStates.put(machineState.getId(), machineState);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public ApplicationState findApplicationState(String id) {
      return applicationStates.get(id);
   }

   public MachineState findMachineState(String id) {
      return machineStates.get(id);
   }

   public ApplicationState findOrCreateApplicationState(String id) {
      ApplicationState applicationState = applicationStates.get(id);

      if (applicationState == null) {
         synchronized (applicationStates) {
            applicationState = applicationStates.get(id);

            if (applicationState == null) {
               applicationState = new ApplicationState(id);
               applicationStates.put(id, applicationState);
            }
         }
      }

      return applicationState;
   }

   public MachineState findOrCreateMachineState(String id) {
      MachineState machineState = machineStates.get(id);

      if (machineState == null) {
         synchronized (machineStates) {
            machineState = machineStates.get(id);

            if (machineState == null) {
               machineState = new MachineState(id);
               machineStates.put(id, machineState);
            }
         }
      }

      return machineState;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_ID, id, other.getId());

      machineNumber = other.getMachineNumber();

      if (other.getCmdbId() != null) {
         cmdbId = other.getCmdbId();
      }
   }

   public ApplicationState removeApplicationState(String id) {
      return applicationStates.remove(id);
   }

   public MachineState removeMachineState(String id) {
      return machineStates.remove(id);
   }

}
