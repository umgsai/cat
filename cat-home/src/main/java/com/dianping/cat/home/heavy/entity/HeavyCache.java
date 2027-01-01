package com.dianping.cat.home.heavy.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.heavy.BaseEntity;
import com.dianping.cat.home.heavy.IVisitor;

public class HeavyCache extends BaseEntity<HeavyCache> {
   private Map<String, Url> urls = new LinkedHashMap<String, Url>();

   private Map<String, Service> services = new LinkedHashMap<String, Service>();

   public HeavyCache() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitHeavyCache(this);
   }

   public HeavyCache addService(Service service) {
      services.put(service.getKey(), service);
      return this;
   }

   public HeavyCache addUrl(Url url) {
      urls.put(url.getKey(), url);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof HeavyCache) {
         HeavyCache _o = (HeavyCache) obj;

         if (!equals(getUrls(), _o.getUrls())) {
            return false;
         }

         if (!equals(getServices(), _o.getServices())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Service findService(String key) {
      return services.get(key);
   }

   public Url findUrl(String key) {
      return urls.get(key);
   }

   public Service findOrCreateService(String key) {
      Service service = services.get(key);

      if (service == null) {
         synchronized (services) {
            service = services.get(key);

            if (service == null) {
               service = new Service(key);
               services.put(key, service);
            }
         }
      }

      return service;
   }

   public Url findOrCreateUrl(String key) {
      Url url = urls.get(key);

      if (url == null) {
         synchronized (urls) {
            url = urls.get(key);

            if (url == null) {
               url = new Url(key);
               urls.put(key, url);
            }
         }
      }

      return url;
   }

   public Map<String, Service> getServices() {
      return services;
   }

   public Map<String, Url> getUrls() {
      return urls;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (urls == null ? 0 : urls.hashCode());
      hash = hash * 31 + (services == null ? 0 : services.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(HeavyCache other) {
   }

   public Service removeService(String key) {
      return services.remove(key);
   }

   public Url removeUrl(String key) {
      return urls.remove(key);
   }

}
