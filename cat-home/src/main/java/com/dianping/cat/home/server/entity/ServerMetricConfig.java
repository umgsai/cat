package com.dianping.cat.home.server.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.server.BaseEntity;
import com.dianping.cat.home.server.IVisitor;

public class ServerMetricConfig extends BaseEntity<ServerMetricConfig> {
   private Map<String, Group> groups = new LinkedHashMap<String, Group>();

   public ServerMetricConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServerMetricConfig(this);
   }

   public ServerMetricConfig addGroup(Group group) {
      groups.put(group.getId(), group);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ServerMetricConfig) {
         ServerMetricConfig _o = (ServerMetricConfig) obj;

         if (!equals(getGroups(), _o.getGroups())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Group findGroup(String id) {
      return groups.get(id);
   }

   public Group findOrCreateGroup(String id) {
      Group group = groups.get(id);

      if (group == null) {
         synchronized (groups) {
            group = groups.get(id);

            if (group == null) {
               group = new Group(id);
               groups.put(id, group);
            }
         }
      }

      return group;
   }

   public Map<String, Group> getGroups() {
      return groups;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (groups == null ? 0 : groups.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ServerMetricConfig other) {
   }

   public Group removeGroup(String id) {
      return groups.remove(id);
   }

}
