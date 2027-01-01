package com.dianping.cat.home.router.entity;

import static com.dianping.cat.home.router.Constants.ATTR_ID;
import static com.dianping.cat.home.router.Constants.ENTITY_SERVER_GROUP;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ServerGroup extends BaseEntity<ServerGroup> {
   @Setter
   private String id;

   @Setter
   private String title;

   private Map<String, GroupServer> groupServers = new LinkedHashMap<String, GroupServer>();

   public ServerGroup() {
   }

   public ServerGroup(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServerGroup(this);
   }

   public ServerGroup addGroupServer(GroupServer groupServer) {
      groupServers.put(groupServer.getId(), groupServer);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ServerGroup) {
         ServerGroup _o = (ServerGroup) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public GroupServer findGroupServer(String id) {
      return groupServers.get(id);
   }

   public GroupServer findOrCreateGroupServer(String id) {
      GroupServer groupServer = groupServers.get(id);

      if (groupServer == null) {
         synchronized (groupServers) {
            groupServer = groupServers.get(id);

            if (groupServer == null) {
               groupServer = new GroupServer(id);
               groupServers.put(id, groupServer);
            }
         }
      }

      return groupServer;
   }

   public Map<String, GroupServer> getGroupServers() {
      return groupServers;
   }

   public String getId() {
      return id;
   }

   public String getTitle() {
      return title;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ServerGroup other) {
      assertAttributeEquals(other, ENTITY_SERVER_GROUP, ATTR_ID, id, other.getId());

      if (other.getTitle() != null) {
         title = other.getTitle();
      }
   }

   public GroupServer removeGroupServer(String id) {
      return groupServers.remove(id);
   }

}
