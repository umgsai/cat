package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_STORAGE_REPORT;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StorageReport extends BaseEntity<StorageReport> {
   @Setter
   private String id;

   @Setter
   private String name;

   @Setter
   private String type;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Set<String> ids = new LinkedHashSet<String>();

   private Set<String> ips = new LinkedHashSet<String>();

   private Set<String> ops = new LinkedHashSet<String>();

   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   public StorageReport() {
   }

   public StorageReport(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStorageReport(this);
   }

   public StorageReport addId(String id) {
      ids.add(id);
      return this;
   }

   public StorageReport addIp(String ip) {
      ips.add(ip);
      return this;
   }

   public StorageReport addMachine(Machine machine) {
      machines.put(machine.getId(), machine);
      return this;
   }

   public StorageReport addOp(String op) {
      ops.add(op);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StorageReport) {
         StorageReport _o = (StorageReport) obj;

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

   public java.util.Date getEndTime() {
      return endTime;
   }

   public String getId() {
      return id;
   }

   public Set<String> getIds() {
      return ids;
   }

   public Set<String> getIps() {
      return ips;
   }

   public Map<String, Machine> getMachines() {
      return machines;
   }

   public String getName() {
      return name;
   }

   public Set<String> getOps() {
      return ops;
   }

   public java.util.Date getStartTime() {
      return startTime;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(StorageReport other) {
      assertAttributeEquals(other, ENTITY_STORAGE_REPORT, ATTR_ID, id, other.getId());

      if (other.getName() != null) {
         name = other.getName();
      }

      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Machine removeMachine(String id) {
      return machines.remove(id);
   }

}
