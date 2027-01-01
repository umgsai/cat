package com.dianping.cat.home.storage.entity;

import static com.dianping.cat.home.storage.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.Constants.ENTITY_STORAGE_GROUP;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.storage.BaseEntity;
import com.dianping.cat.home.storage.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StorageGroup extends BaseEntity<StorageGroup> {
   @Setter
   private String id;

   @Setter
   private Link link;

   private Map<String, Storage> storages = new LinkedHashMap<String, Storage>();

   public StorageGroup() {
   }

   public StorageGroup(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStorageGroup(this);
   }

   public StorageGroup addStorage(Storage storage) {
      storages.put(storage.getId(), storage);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StorageGroup) {
         StorageGroup _o = (StorageGroup) obj;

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

   public String getId() {
      return id;
   }

   public Link getLink() {
      return link;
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
   public void mergeAttributes(StorageGroup other) {
      assertAttributeEquals(other, ENTITY_STORAGE_GROUP, ATTR_ID, id, other.getId());

   }

   public Storage removeStorage(String id) {
      return storages.remove(id);
   }

}
