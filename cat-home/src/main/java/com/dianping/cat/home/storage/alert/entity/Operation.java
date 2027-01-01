package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_OPERATION;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Operation extends BaseEntity<Operation> {
   @Setter
   private String id;

   @Setter
   private int level;

   @Setter
   private int count;

   private Map<String, Target> targets = new LinkedHashMap<String, Target>();

   public Operation() {
   }

   public Operation(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitOperation(this);
   }

   public Operation addTarget(Target target) {
      targets.put(target.getId(), target);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Operation) {
         Operation _o = (Operation) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Target findTarget(String id) {
      return targets.get(id);
   }

   public Target findOrCreateTarget(String id) {
      Target target = targets.get(id);

      if (target == null) {
         synchronized (targets) {
            target = targets.get(id);

            if (target == null) {
               target = new Target(id);
               targets.put(id, target);
            }
         }
      }

      return target;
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

   public Map<String, Target> getTargets() {
      return targets;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Operation incCount() {
      count++;
      return this;
   }

   public Operation incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Operation other) {
      assertAttributeEquals(other, ENTITY_OPERATION, ATTR_ID, id, other.getId());

      level = other.getLevel();

      count = other.getCount();
   }

   public Target removeTarget(String id) {
      return targets.remove(id);
   }

}
