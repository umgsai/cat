package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_OPERATION;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Operation extends BaseEntity<Operation> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private int level;

   @Getter
   @Setter
   private int count;

   @Getter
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
