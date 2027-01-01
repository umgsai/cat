package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_MINUTE;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_PERIOD;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Period extends BaseEntity<Period> {
   @Getter
   @Setter
   private int minute;

   @Getter
   @Setter
   private int threadCount;

   @Getter
   @Setter
   private int daemonCount;

   @Getter
   @Setter
   private int totalStartedCount;

   @Getter
   @Setter
   private int catThreadCount;

   @Getter
   @Setter
   private int pigeonThreadCount;

   @Getter
   @Setter
   private int httpThreadCount;

   @Getter
   @Setter
   private long newGcCount;

   @Getter
   @Setter
   private long oldGcCount;

   @Getter
   @Setter
   private long memoryFree;

   @Getter
   @Setter
   private long heapUsage;

   @Getter
   @Setter
   private long noneHeapUsage;

   @Getter
   @Setter
   private double systemLoadAverage;

   @Getter
   @Setter
   private long catMessageProduced;

   @Getter
   @Setter
   private long catMessageOverflow;

   @Getter
   @Setter
   private double catMessageSize;

   @Getter
   private List<Disk> disks = new ArrayList<Disk>();

   @Getter
   private Map<String, Extension> extensions = new LinkedHashMap<String, Extension>();

   @Getter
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
