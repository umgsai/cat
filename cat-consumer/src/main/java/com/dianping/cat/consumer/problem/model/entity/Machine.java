package com.dianping.cat.consumer.problem.model.entity;

import static com.dianping.cat.consumer.problem.model.Constants.ATTR_IP;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_MACHINE;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Machine extends BaseEntity<Machine> {
   @Setter
   @Accessors(chain = true)
   private String ip;

   private List<Entry> entries = new ArrayList<Entry>();

   private Map<String, Entity> entities = new LinkedHashMap<String, Entity>();

   public Machine() {
   }

   public Machine(String ip) {
      this.ip = ip;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachine(this);
   }

   public Machine addEntity(Entity entity) {
      entities.put(entity.getId(), entity);
      return this;
   }

   public Machine addEntry(Entry entry) {
      entries.add(entry);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Machine) {
         Machine _o = (Machine) obj;

         if (!equals(getIp(), _o.getIp())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Entity findEntity(String id) {
      return entities.get(id);
   }

   public Entity findOrCreateEntity(String id) {
      Entity entity = entities.get(id);

      if (entity == null) {
         synchronized (entities) {
            entity = entities.get(id);

            if (entity == null) {
               entity = new Entity(id);
               entities.put(id, entity);
            }
         }
      }

      return entity;
   }

   public Map<String, Entity> getEntities() {
      return entities;
   }

   public List<Entry> getEntries() {
      return entries;
   }

   public String getIp() {
      return ip;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (ip == null ? 0 : ip.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Machine other) {
      assertAttributeEquals(other, ENTITY_MACHINE, ATTR_IP, ip, other.getIp());

   }

   public Entity removeEntity(String id) {
      return entities.remove(id);
   }

}
