package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_STORAGE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Storage extends BaseEntity<Storage> {
   @Setter
   private String id;

   @Setter
   private int level;

   @Setter
   private int count;

   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   public Storage() {
   }

   public Storage(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStorage(this);
   }

   public Storage addMachine(Machine machine) {
      machines.put(machine.getId(), machine);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Storage) {
         Storage _o = (Storage) obj;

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

   public int getCount() {
      return count;
   }

   public String getId() {
      return id;
   }

   public int getLevel() {
      return level;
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

   public Storage incCount() {
      count++;
      return this;
   }

   public Storage incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Storage other) {
      assertAttributeEquals(other, ENTITY_STORAGE, ATTR_ID, id, other.getId());

      level = other.getLevel();

      count = other.getCount();
   }

   public Machine removeMachine(String id) {
      return machines.remove(id);
   }

}
