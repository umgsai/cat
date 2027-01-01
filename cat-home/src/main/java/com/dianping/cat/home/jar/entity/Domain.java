package com.dianping.cat.home.jar.entity;

import static com.dianping.cat.home.jar.Constants.ATTR_ID;
import static com.dianping.cat.home.jar.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.jar.BaseEntity;
import com.dianping.cat.home.jar.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Domain extends BaseEntity<Domain> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addMachine(Machine machine) {
      machines.put(machine.getId(), machine);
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

   public Machine findMachine(String id) {
      return machines.get(id);
   }

   public Machine findOrCreateMachine(String id) {
      Machine machine = machines.get(id);

      if (machine == null) {
         synchronized (machines) {
            machine = machines.get(id);

            if (machine == null) {
               machine = new Machine(id);
               machines.put(id, machine);
            }
         }
      }

      return machine;
   }

   public String getId() {
      return id;
   }

   public Map<String, Machine> getMachines() {
      return machines;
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

   }

   public Machine removeMachine(String id) {
      return machines.remove(id);
   }

}
