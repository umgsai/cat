package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class OsInfo extends BaseEntity<OsInfo> {
   @Setter
   private String name;

   @Setter
   private String arch;

   @Setter
   private String version;

   @Setter
   private int availableProcessors;

   @Setter
   private double systemLoadAverage;

   @Setter
   private long processTime;

   @Setter
   private long totalPhysicalMemory;

   @Setter
   private long freePhysicalMemory;

   @Setter
   private long committedVirtualMemory;

   @Setter
   private long totalSwapSpace;

   @Setter
   private long freeSwapSpace;

   public OsInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitOs(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof OsInfo) {
         OsInfo _o = (OsInfo) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         if (!equals(getArch(), _o.getArch())) {
            return false;
         }

         if (!equals(getVersion(), _o.getVersion())) {
            return false;
         }

         if (getAvailableProcessors() != _o.getAvailableProcessors()) {
            return false;
         }

         if (getSystemLoadAverage() != _o.getSystemLoadAverage()) {
            return false;
         }

         if (getProcessTime() != _o.getProcessTime()) {
            return false;
         }

         if (getTotalPhysicalMemory() != _o.getTotalPhysicalMemory()) {
            return false;
         }

         if (getFreePhysicalMemory() != _o.getFreePhysicalMemory()) {
            return false;
         }

         if (getCommittedVirtualMemory() != _o.getCommittedVirtualMemory()) {
            return false;
         }

         if (getTotalSwapSpace() != _o.getTotalSwapSpace()) {
            return false;
         }

         if (getFreeSwapSpace() != _o.getFreeSwapSpace()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getArch() {
      return arch;
   }

   public int getAvailableProcessors() {
      return availableProcessors;
   }

   public long getCommittedVirtualMemory() {
      return committedVirtualMemory;
   }

   public long getFreePhysicalMemory() {
      return freePhysicalMemory;
   }

   public long getFreeSwapSpace() {
      return freeSwapSpace;
   }

   public String getName() {
      return name;
   }

   public long getProcessTime() {
      return processTime;
   }

   public double getSystemLoadAverage() {
      return systemLoadAverage;
   }

   public long getTotalPhysicalMemory() {
      return totalPhysicalMemory;
   }

   public long getTotalSwapSpace() {
      return totalSwapSpace;
   }

   public String getVersion() {
      return version;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());
      hash = hash * 31 + (arch == null ? 0 : arch.hashCode());
      hash = hash * 31 + (version == null ? 0 : version.hashCode());
      hash = hash * 31 + availableProcessors;
      hash = hash * 31 + (int) (Double.doubleToLongBits(systemLoadAverage) ^ (Double.doubleToLongBits(systemLoadAverage) >>> 32));
      hash = hash * 31 + (int) (processTime ^ (processTime >>> 32));
      hash = hash * 31 + (int) (totalPhysicalMemory ^ (totalPhysicalMemory >>> 32));
      hash = hash * 31 + (int) (freePhysicalMemory ^ (freePhysicalMemory >>> 32));
      hash = hash * 31 + (int) (committedVirtualMemory ^ (committedVirtualMemory >>> 32));
      hash = hash * 31 + (int) (totalSwapSpace ^ (totalSwapSpace >>> 32));
      hash = hash * 31 + (int) (freeSwapSpace ^ (freeSwapSpace >>> 32));

      return hash;
   }

   @Override
   public void mergeAttributes(OsInfo other) {
      if (other.getName() != null) {
         name = other.getName();
      }

      if (other.getArch() != null) {
         arch = other.getArch();
      }

      if (other.getVersion() != null) {
         version = other.getVersion();
      }

      availableProcessors = other.getAvailableProcessors();

      systemLoadAverage = other.getSystemLoadAverage();

      processTime = other.getProcessTime();

      totalPhysicalMemory = other.getTotalPhysicalMemory();

      freePhysicalMemory = other.getFreePhysicalMemory();

      committedVirtualMemory = other.getCommittedVirtualMemory();

      totalSwapSpace = other.getTotalSwapSpace();

      freeSwapSpace = other.getFreeSwapSpace();
   }

}
