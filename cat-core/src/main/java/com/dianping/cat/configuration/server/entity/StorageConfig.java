package com.dianping.cat.configuration.server.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.server.BaseEntity;
import com.dianping.cat.configuration.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class StorageConfig extends BaseEntity<StorageConfig> {
   @Setter
   private String localBaseDir = "target/bucket";

   @Setter
   private int maxHdfsStorageTime = 15;

   @Setter
   private int localReportStorageTime = 3;

   @Setter
   private int localLogivewStorageTime = 7;

   @Setter
   private boolean harMode = true;

   private Map<String, HdfsConfig> hdfses = new LinkedHashMap<String, HdfsConfig>();

   private Map<String, HarfsConfig> harfses = new LinkedHashMap<String, HarfsConfig>();

   private Map<String, Property> properties = new LinkedHashMap<String, Property>();

   @Setter
   private int uploadThread = 5;

   public StorageConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStorage(this);
   }

   public StorageConfig addHarfs(HarfsConfig harfs) {
      harfses.put(harfs.getId(), harfs);
      return this;
   }

   public StorageConfig addHdfs(HdfsConfig hdfs) {
      hdfses.put(hdfs.getId(), hdfs);
      return this;
   }

   public StorageConfig addProperty(Property property) {
      properties.put(property.getName(), property);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof StorageConfig) {
         StorageConfig _o = (StorageConfig) obj;

         if (!equals(getLocalBaseDir(), _o.getLocalBaseDir())) {
            return false;
         }

         if (getMaxHdfsStorageTime() != _o.getMaxHdfsStorageTime()) {
            return false;
         }

         if (getLocalReportStorageTime() != _o.getLocalReportStorageTime()) {
            return false;
         }

         if (getLocalLogivewStorageTime() != _o.getLocalLogivewStorageTime()) {
            return false;
         }

         if (getHarMode() != _o.getHarMode()) {
            return false;
         }

         if (!equals(getHdfses(), _o.getHdfses())) {
            return false;
         }

         if (!equals(getHarfses(), _o.getHarfses())) {
            return false;
         }

         if (!equals(getProperties(), _o.getProperties())) {
            return false;
         }

         if (getUploadThread() != _o.getUploadThread()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public HarfsConfig findHarfs(String id) {
      return harfses.get(id);
   }

   public HdfsConfig findHdfs(String id) {
      return hdfses.get(id);
   }

   public Property findProperty(String name) {
      return properties.get(name);
   }

   public Map<String, HarfsConfig> getHarfses() {
      return harfses;
   }

   public boolean getHarMode() {
      return harMode;
   }

   public Map<String, HdfsConfig> getHdfses() {
      return hdfses;
   }

   public String getLocalBaseDir() {
      return localBaseDir;
   }

   public int getLocalLogivewStorageTime() {
      return localLogivewStorageTime;
   }

   public int getLocalReportStorageTime() {
      return localReportStorageTime;
   }

   public int getMaxHdfsStorageTime() {
      return maxHdfsStorageTime;
   }

   public Map<String, Property> getProperties() {
      return properties;
   }

   public int getUploadThread() {
      return uploadThread;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (localBaseDir == null ? 0 : localBaseDir.hashCode());
      hash = hash * 31 + maxHdfsStorageTime;
      hash = hash * 31 + localReportStorageTime;
      hash = hash * 31 + localLogivewStorageTime;
      hash = hash * 31 + (harMode ? 1 : 0);
      hash = hash * 31 + (hdfses == null ? 0 : hdfses.hashCode());
      hash = hash * 31 + (harfses == null ? 0 : harfses.hashCode());
      hash = hash * 31 + (properties == null ? 0 : properties.hashCode());
      hash = hash * 31 + uploadThread;

      return hash;
   }

   public boolean isHarMode() {
      return harMode;
   }

   @Override
   public void mergeAttributes(StorageConfig other) {
      if (other.getLocalBaseDir() != null) {
         localBaseDir = other.getLocalBaseDir();
      }

      maxHdfsStorageTime = other.getMaxHdfsStorageTime();

      localReportStorageTime = other.getLocalReportStorageTime();

      localLogivewStorageTime = other.getLocalLogivewStorageTime();

      harMode = other.getHarMode();

      uploadThread = other.getUploadThread();
   }

   public HarfsConfig removeHarfs(String id) {
      return harfses.remove(id);
   }

   public HdfsConfig removeHdfs(String id) {
      return hdfses.remove(id);
   }

   public Property removeProperty(String name) {
      return properties.remove(name);
   }

}
