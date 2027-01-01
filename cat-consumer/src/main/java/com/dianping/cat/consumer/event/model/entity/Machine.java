package com.dianping.cat.consumer.event.model.entity;

import static com.dianping.cat.consumer.event.model.Constants.ATTR_IP;
import static com.dianping.cat.consumer.event.model.Constants.ENTITY_MACHINE;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.event.model.BaseEntity;
import com.dianping.cat.consumer.event.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Machine extends BaseEntity<Machine> {
   @Setter
   @Accessors(chain = true)
   private String ip;

   private Map<String, EventType> types = new ConcurrentHashMap<String, EventType>();

   public Machine() {
   }

   public Machine(String ip) {
      this.ip = ip;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachine(this);
   }

   public Machine addType(EventType type) {
      types.put(type.getId(), type);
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

   public EventType findType(String id) {
      return types.get(id);
   }

   public EventType findOrCreateType(String id) {
      EventType type = types.get(id);

      if (type == null) {
         synchronized (types) {
            type = types.get(id);

            if (type == null) {
               type = new EventType(id);
               types.put(id, type);
            }
         }
      }

      return type;
   }

   public String getIp() {
      return ip;
   }

   public Map<String, EventType> getTypes() {
      return types;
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

   public EventType removeType(String id) {
      return types.remove(id);
   }

}
