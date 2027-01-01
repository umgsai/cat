package com.dianping.cat.configuration.server.filter.entity;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.configuration.server.filter.BaseEntity;
import com.dianping.cat.configuration.server.filter.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class ServerFilterConfig extends BaseEntity<ServerFilterConfig> {
   private Set<String> transactionTypes = new LinkedHashSet<String>();

   private Set<String> transactionNames = new LinkedHashSet<String>();

   private Set<String> domains = new LinkedHashSet<String>();

   private Map<String, CrashLogDomain> crashLogDomains = new LinkedHashMap<String, CrashLogDomain>();

   @Setter
   @Accessors(chain = true)
   private AtomicTreeConfig atomicTreeConfig;

   public ServerFilterConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitServerFilterConfig(this);
   }

   public ServerFilterConfig addCrashLogDomain(CrashLogDomain crashLogDomain) {
      crashLogDomains.put(crashLogDomain.getId(), crashLogDomain);
      return this;
   }

   public ServerFilterConfig addDomain(String domain) {
      domains.add(domain);
      return this;
   }

   public ServerFilterConfig addTransactionName(String transactionName) {
      transactionNames.add(transactionName);
      return this;
   }

   public ServerFilterConfig addTransactionType(String transactionType) {
      transactionTypes.add(transactionType);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ServerFilterConfig) {
         ServerFilterConfig _o = (ServerFilterConfig) obj;

         if (!equals(getTransactionTypes(), _o.getTransactionTypes())) {
            return false;
         }

         if (!equals(getTransactionNames(), _o.getTransactionNames())) {
            return false;
         }

         if (!equals(getDomains(), _o.getDomains())) {
            return false;
         }

         if (!equals(getCrashLogDomains(), _o.getCrashLogDomains())) {
            return false;
         }

         if (!equals(getAtomicTreeConfig(), _o.getAtomicTreeConfig())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public CrashLogDomain findCrashLogDomain(String id) {
      return crashLogDomains.get(id);
   }

   public AtomicTreeConfig getAtomicTreeConfig() {
      return atomicTreeConfig;
   }

   public Map<String, CrashLogDomain> getCrashLogDomains() {
      return crashLogDomains;
   }

   public Set<String> getDomains() {
      return domains;
   }

   public Set<String> getTransactionNames() {
      return transactionNames;
   }

   public Set<String> getTransactionTypes() {
      return transactionTypes;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      for (String e : transactionTypes) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }

      for (String e : transactionNames) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }

      for (String e : domains) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }

      hash = hash * 31 + (crashLogDomains == null ? 0 : crashLogDomains.hashCode());
      hash = hash * 31 + (atomicTreeConfig == null ? 0 : atomicTreeConfig.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ServerFilterConfig other) {
   }

   public CrashLogDomain removeCrashLogDomain(String id) {
      return crashLogDomains.remove(id);
   }

}
