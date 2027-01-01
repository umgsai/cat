package com.dianping.cat.home.router.entity;

import static com.dianping.cat.home.router.Constants.ATTR_ID;
import static com.dianping.cat.home.router.Constants.ENTITY_NETWORK_POLICY;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class NetworkPolicy extends BaseEntity<NetworkPolicy> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String title;

   @Getter
   @Setter
   private boolean block = false;

   @Getter
   @Setter
   private String serverGroup;

   @Getter
   private Map<String, Network> networks = new LinkedHashMap<String, Network>();

   public NetworkPolicy() {
   }

   public NetworkPolicy(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitNetworkPolicy(this);
   }

   public NetworkPolicy addNetwork(Network network) {
      networks.put(network.getId(), network);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof NetworkPolicy) {
         NetworkPolicy _o = (NetworkPolicy) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Network findNetwork(String id) {
      return networks.get(id);
   }

   public Network findOrCreateNetwork(String id) {
      Network network = networks.get(id);

      if (network == null) {
         synchronized (networks) {
            network = networks.get(id);

            if (network == null) {
               network = new Network(id);
               networks.put(id, network);
            }
         }
      }

      return network;
   }

   @Tolerate
   public boolean getBlock() {
      return block;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(NetworkPolicy other) {
      assertAttributeEquals(other, ENTITY_NETWORK_POLICY, ATTR_ID, id, other.getId());

      if (other.getTitle() != null) {
         title = other.getTitle();
      }

      block = other.getBlock();

      if (other.getServerGroup() != null) {
         serverGroup = other.getServerGroup();
      }
   }

   public Network removeNetwork(String id) {
      return networks.remove(id);
   }

}
