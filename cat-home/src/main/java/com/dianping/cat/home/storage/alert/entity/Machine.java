package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_MACHINE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Machine extends BaseEntity<Machine> {
   @Setter
   private String id;

   @Setter
   private int level;

   @Setter
   private int count;

   private Map<String, Operation> operations = new LinkedHashMap<String, Operation>();

   public Machine() {
   }

   public Machine(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachine(this);
   }

   public Machine addOperation(Operation operation) {
      operations.put(operation.getId(), operation);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Machine) {
         Machine _o = (Machine) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Operation findOperation(String id) {
      return operations.get(id);
   }

   public Operation findOrCreateOperation(String id) {
      Operation operation = operations.get(id);

      if (operation == null) {
         synchronized (operations) {
            operation = operations.get(id);

            if (operation == null) {
               operation = new Operation(id);
               operations.put(id, operation);
            }
         }
      }

      return operation;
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

   public Map<String, Operation> getOperations() {
      return operations;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Machine incCount() {
      count++;
      return this;
   }

   public Machine incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Machine other) {
      assertAttributeEquals(other, ENTITY_MACHINE, ATTR_ID, id, other.getId());

      level = other.getLevel();

      count = other.getCount();
   }

   public Operation removeOperation(String id) {
      return operations.remove(id);
   }

}
