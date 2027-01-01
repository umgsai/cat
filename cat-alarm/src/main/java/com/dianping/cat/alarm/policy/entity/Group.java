package com.dianping.cat.alarm.policy.entity;

import static com.dianping.cat.alarm.policy.Constants.ATTR_ID;
import static com.dianping.cat.alarm.policy.Constants.ENTITY_GROUP;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.alarm.policy.BaseEntity;
import com.dianping.cat.alarm.policy.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Group extends BaseEntity<Group> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Level> levels = new LinkedHashMap<String, Level>();

   public Group() {
   }

   public Group(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGroup(this);
   }

   public Group addLevel(Level level) {
      levels.put(level.getId(), level);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Group) {
         Group _o = (Group) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Level findLevel(String id) {
      return levels.get(id);
   }

   public Level findOrCreateLevel(String id) {
      Level level = levels.get(id);

      if (level == null) {
         synchronized (levels) {
            level = levels.get(id);

            if (level == null) {
               level = new Level(id);
               levels.put(id, level);
            }
         }
      }

      return level;
   }

   public String getId() {
      return id;
   }

   public Map<String, Level> getLevels() {
      return levels;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Group other) {
      assertAttributeEquals(other, ENTITY_GROUP, ATTR_ID, id, other.getId());

   }

   public Level removeLevel(String id) {
      return levels.remove(id);
   }

}
