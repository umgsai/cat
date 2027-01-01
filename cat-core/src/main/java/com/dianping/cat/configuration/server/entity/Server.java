package com.dianping.cat.configuration.server.entity;

import static com.dianping.cat.configuration.server.Constants.ATTR_ID;
import static com.dianping.cat.configuration.server.Constants.ENTITY_SERVER;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Server extends BaseEntity<Server> {
   @Getter
   @Setter
   private String id;

   @Getter
   private Map<String, Property> properties = new LinkedHashMap<String, Property>();

   @Getter
   @Setter
   private StorageConfig storage;

   @Getter
   @Setter
   private ConsumerConfig consumer;

   public Server() {
   }

   public Server(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServer(this);
   }

   public Server addProperty(Property property) {
      properties.put(property.getName(), property);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Server) {
         Server _o = (Server) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Property findProperty(String name) {
      return properties.get(name);
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Server other) {
      assertAttributeEquals(other, ENTITY_SERVER, ATTR_ID, id, other.getId());

   }

   public Property removeProperty(String name) {
      return properties.remove(name);
   }

}
