package com.dianping.cat.configuration.model.entity;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.configuration.model.BaseEntity;
import com.dianping.cat.configuration.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ClientConfig extends BaseEntity<ClientConfig> {
   @Setter
   private boolean enabled = true;

   @Setter
   private Host host;

   @Setter
   private Domain domain;

   private List<Server> servers = new ArrayList<Server>();

   private Map<String, Property> properties = new LinkedHashMap<String, Property>();

   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public ClientConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitConfig(this);
   }

   public ClientConfig addProperty(Property property) {
      properties.put(property.getName(), property);
      return this;
   }

   public ClientConfig addServer(Server server) {
      servers.add(server);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ClientConfig) {
         ClientConfig _o = (ClientConfig) obj;

         if (getEnabled() != _o.getEnabled()) {
            return false;
         }

         if (!equals(getHost(), _o.getHost())) {
            return false;
         }

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         if (!equals(getServers(), _o.getServers())) {
            return false;
         }

         if (!equals(getProperties(), _o.getProperties())) {
            return false;
         }

         if (!dynamicAttributes.equals(_o.getDynamicAttributes())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Property findProperty(String name) {
      return properties.get(name);
   }

   public Server findServer(String ip) {
      for (Server server : servers) {
         if (!equals(server.getIp(), ip)) {
            continue;
         }

         return server;
      }

      return null;
   }

   public Property findOrCreateProperty(String name) {
      Property property = properties.get(name);

      if (property == null) {
         synchronized (properties) {
            property = properties.get(name);

            if (property == null) {
               property = new Property(name);
               properties.put(name, property);
            }
         }
      }

      return property;
   }

   public Server findOrCreateServer(String ip) {
      synchronized (servers) {
         for (Server server : servers) {
            if (!equals(server.getIp(), ip)) {
               continue;
            }

            return server;
         }

         Server server = new Server(ip);

         servers.add(server);
         return server;
      }
   }

   public String getDynamicAttribute(String name) {
      return dynamicAttributes.get(name);
   }

   public Map<String, String> getDynamicAttributes() {
      return dynamicAttributes;
   }

   public Domain getDomain() {
      return domain;
   }

   public boolean getEnabled() {
      return enabled;
   }

   public Host getHost() {
      return host;
   }

   public Map<String, Property> getProperties() {
      return properties;
   }

   public List<Server> getServers() {
      return servers;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (enabled ? 1 : 0);
      hash = hash * 31 + (host == null ? 0 : host.hashCode());
      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());
      for (Server e : servers) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }

      hash = hash * 31 + (properties == null ? 0 : properties.hashCode());
      hash = hash * 31 + dynamicAttributes.hashCode();

      return hash;
   }

   public boolean isEnabled() {
      return enabled;
   }

   @Override
   public void mergeAttributes(ClientConfig other) {
      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

      enabled = other.getEnabled();
   }

   public Property removeProperty(String name) {
      return properties.remove(name);
   }

   public Server removeServer(String ip) {
      int len = servers.size();

      for (int i = 0; i < len; i++) {
         Server server = servers.get(i);

         if (!equals(server.getIp(), ip)) {
            continue;
         }

         return servers.remove(i);
      }

      return null;
   }

   public ClientConfig setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
      return this;
   }

}
