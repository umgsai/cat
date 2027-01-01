package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_STORAGE_ALERT_INFO;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StorageAlertInfo extends BaseEntity<StorageAlertInfo> {
   @Setter
   private String id;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Map<String, Storage> storages = new LinkedHashMap<String, Storage>();

   public StorageAlertInfo() {
   }

   public StorageAlertInfo(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStorageAlertInfo(this);
   }

   public StorageAlertInfo addStorage(Storage storage) {
      storages.put(storage.getId(), storage);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StorageAlertInfo) {
         StorageAlertInfo _o = (StorageAlertInfo) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Storage findStorage(String id) {
      return storages.get(id);
   }

   public Storage findOrCreateStorage(String id) {
      Storage storage = storages.get(id);

      if (storage == null) {
         synchronized (storages) {
            storage = storages.get(id);

            if (storage == null) {
               storage = new Storage(id);
               storages.put(id, storage);
            }
         }
      }

      return storage;
   }

   public java.util.Date getEndTime() {
      return endTime;
   }

   public String getId() {
      return id;
   }

   public java.util.Date getStartTime() {
      return startTime;
   }

   public Map<String, Storage> getStorages() {
      return storages;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(StorageAlertInfo other) {
      assertAttributeEquals(other, ENTITY_STORAGE_ALERT_INFO, ATTR_ID, id, other.getId());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Storage removeStorage(String id) {
      return storages.remove(id);
   }

}
