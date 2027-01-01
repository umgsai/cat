package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_MINUTE;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_PERIOD;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Period extends BaseEntity<Period> {
   @Setter
   private int minute;

   @Setter
   private int threadCount;

   @Setter
   private int daemonCount;

   @Setter
   private int totalStartedCount;

   @Setter
   private int catThreadCount;

   @Setter
   private int pigeonThreadCount;

   @Setter
   private int httpThreadCount;

   @Setter
   private long newGcCount;

   @Setter
   private long oldGcCount;

   @Setter
   private long memoryFree;

   @Setter
   private long heapUsage;

   @Setter
   private long noneHeapUsage;

   @Setter
   private double systemLoadAverage;

   @Setter
   private long catMessageProduced;

   @Setter
   private long catMessageOverflow;

   @Setter
   private double catMessageSize;

   private List<Disk> disks = new ArrayList<Disk>();

   private Map<String, Extension> extensions = new LinkedHashMap<String, Extension>();

   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public Period() {
   }

   public Period(int minute) {
      this.minute = minute;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitPeriod(this);
   }

   public Period addDisk(Disk disk) {
      disks.add(disk);
      return this;
   }

   public Period addExtension(Extension extension) {
      extensions.put(extension.getId(), extension);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Period) {
         Period _o = (Period) obj;

         if (getMinute() != _o.getMinute()) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Disk findDisk(String path) {
      for (Disk disk : disks) {
         if (!equals(disk.getPath(), path)) {
            continue;
         }

         return disk;
      }

      return null;
   }

   public Extension findExtension(String id) {
      return extensions.get(id);
   }

   public Extension findOrCreateExtension(String id) {
      Extension extension = extensions.get(id);

      if (extension == null) {
         synchronized (extensions) {
            extension = extensions.get(id);

            if (extension == null) {
               extension = new Extension(id);
               extensions.put(id, extension);
            }
         }
      }

      return extension;
   }

   public String getDynamicAttribute(String name) {
      return dynamicAttributes.get(name);
   }

   public Map<String, String> getDynamicAttributes() {
      return dynamicAttributes;
   }

   public long getCatMessageOverflow() {
      return catMessageOverflow;
   }

   public long getCatMessageProduced() {
      return catMessageProduced;
   }

   public double getCatMessageSize() {
      return catMessageSize;
   }

   public int getCatThreadCount() {
      return catThreadCount;
   }

   public int getDaemonCount() {
      return daemonCount;
   }

   public List<Disk> getDisks() {
      return disks;
   }

   public Map<String, Extension> getExtensions() {
      return extensions;
   }

   public long getHeapUsage() {
      return heapUsage;
   }

   public int getHttpThreadCount() {
      return httpThreadCount;
   }

   public long getMemoryFree() {
      return memoryFree;
   }

   public int getMinute() {
      return minute;
   }

   public long getNewGcCount() {
      return newGcCount;
   }

   public long getNoneHeapUsage() {
      return noneHeapUsage;
   }

   public long getOldGcCount() {
      return oldGcCount;
   }

   public int getPigeonThreadCount() {
      return pigeonThreadCount;
   }

   public double getSystemLoadAverage() {
      return systemLoadAverage;
   }

   public int getThreadCount() {
      return threadCount;
   }

   public int getTotalStartedCount() {
      return totalStartedCount;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + minute;

      return hash;
   }

   @Override
   public void mergeAttributes(Period other) {
      assertAttributeEquals(other, ENTITY_PERIOD, ATTR_MINUTE, minute, other.getMinute());

      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

      threadCount = other.getThreadCount();

      daemonCount = other.getDaemonCount();

      totalStartedCount = other.getTotalStartedCount();

      catThreadCount = other.getCatThreadCount();

      pigeonThreadCount = other.getPigeonThreadCount();

      httpThreadCount = other.getHttpThreadCount();

      newGcCount = other.getNewGcCount();

      oldGcCount = other.getOldGcCount();

      memoryFree = other.getMemoryFree();

      heapUsage = other.getHeapUsage();

      noneHeapUsage = other.getNoneHeapUsage();

      systemLoadAverage = other.getSystemLoadAverage();

      catMessageProduced = other.getCatMessageProduced();

      catMessageOverflow = other.getCatMessageOverflow();

      catMessageSize = other.getCatMessageSize();
   }

   public Disk removeDisk(String path) {
      int len = disks.size();

      for (int i = 0; i < len; i++) {
         Disk disk = disks.get(i);

         if (!equals(disk.getPath(), path)) {
            continue;
         }

         return disks.remove(i);
      }

      return null;
   }

   public Extension removeExtension(String id) {
      return extensions.remove(id);
   }

   public void setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
   }

}
