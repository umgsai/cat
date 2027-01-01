package com.dianping.cat.home.router.entity;

import static com.dianping.cat.home.router.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.router.Constants.ENTITY_ROUTER_CONFIG;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class RouterConfig extends BaseEntity<RouterConfig> {
   @Setter
   private String backupServer;

   @Setter
   private int backupServerPort;

   private Map<String, DefaultServer> defaultServers = new LinkedHashMap<String, DefaultServer>();

   private Map<String, NetworkPolicy> networkPolicies = new LinkedHashMap<String, NetworkPolicy>();

   private Map<String, ServerGroup> serverGroups = new LinkedHashMap<String, ServerGroup>();

   private Map<String, Domain> domains = new LinkedHashMap<String, Domain>();

   @Setter
   private java.util.Date startTime;

   @Setter
   private String domain;

   @Setter
   private java.util.Date endTime;

   public RouterConfig() {
   }

   public RouterConfig(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRouterConfig(this);
   }

   public RouterConfig addDefaultServer(DefaultServer defaultServer) {
      defaultServers.put(defaultServer.getId(), defaultServer);
      return this;
   }

   public RouterConfig addDomain(Domain domain) {
      domains.put(domain.getId(), domain);
      return this;
   }

   public RouterConfig addNetworkPolicy(NetworkPolicy networkPolicy) {
      networkPolicies.put(networkPolicy.getId(), networkPolicy);
      return this;
   }

   public RouterConfig addServerGroup(ServerGroup serverGroup) {
      serverGroups.put(serverGroup.getId(), serverGroup);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof RouterConfig) {
         RouterConfig _o = (RouterConfig) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public DefaultServer findDefaultServer(String id) {
      return defaultServers.get(id);
   }

   public Domain findDomain(String id) {
      return domains.get(id);
   }

   public NetworkPolicy findNetworkPolicy(String id) {
      return networkPolicies.get(id);
   }

   public ServerGroup findServerGroup(String id) {
      return serverGroups.get(id);
   }

   public Domain findOrCreateDomain(String id) {
      Domain domain = domains.get(id);

      if (domain == null) {
         synchronized (domains) {
            domain = domains.get(id);

            if (domain == null) {
               domain = new Domain(id);
               domains.put(id, domain);
            }
         }
      }

      return domain;
   }

   public NetworkPolicy findOrCreateNetworkPolicy(String id) {
      NetworkPolicy networkPolicy = networkPolicies.get(id);

      if (networkPolicy == null) {
         synchronized (networkPolicies) {
            networkPolicy = networkPolicies.get(id);

            if (networkPolicy == null) {
               networkPolicy = new NetworkPolicy(id);
               networkPolicies.put(id, networkPolicy);
            }
         }
      }

      return networkPolicy;
   }

   public ServerGroup findOrCreateServerGroup(String id) {
      ServerGroup serverGroup = serverGroups.get(id);

      if (serverGroup == null) {
         synchronized (serverGroups) {
            serverGroup = serverGroups.get(id);

            if (serverGroup == null) {
               serverGroup = new ServerGroup(id);
               serverGroups.put(id, serverGroup);
            }
         }
      }

      return serverGroup;
   }

   public String getBackupServer() {
      return backupServer;
   }

   public int getBackupServerPort() {
      return backupServerPort;
   }

   public Map<String, DefaultServer> getDefaultServers() {
      return defaultServers;
   }

   public String getDomain() {
      return domain;
   }

   public Map<String, Domain> getDomains() {
      return domains;
   }

   public java.util.Date getEndTime() {
      return endTime;
   }

   public Map<String, NetworkPolicy> getNetworkPolicies() {
      return networkPolicies;
   }

   public Map<String, ServerGroup> getServerGroups() {
      return serverGroups;
   }

   public java.util.Date getStartTime() {
      return startTime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(RouterConfig other) {
      assertAttributeEquals(other, ENTITY_ROUTER_CONFIG, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getBackupServer() != null) {
         backupServer = other.getBackupServer();
      }

      backupServerPort = other.getBackupServerPort();

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public DefaultServer removeDefaultServer(String id) {
      return defaultServers.remove(id);
   }

   public Domain removeDomain(String id) {
      return domains.remove(id);
   }

   public NetworkPolicy removeNetworkPolicy(String id) {
      return networkPolicies.remove(id);
   }

   public ServerGroup removeServerGroup(String id) {
      return serverGroups.remove(id);
   }

}
