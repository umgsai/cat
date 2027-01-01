package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class OsInfo extends BaseEntity<OsInfo> {
   @Setter
   private String m_name;

   @Setter
   private String m_arch;

   @Setter
   private String m_version;

   @Setter
   private int m_availableProcessors;

   @Setter
   private double m_systemLoadAverage;

   @Setter
   private long m_processTime;

   @Setter
   private long m_totalPhysicalMemory;

   @Setter
   private long m_freePhysicalMemory;

   @Setter
   private long m_committedVirtualMemory;

   @Setter
   private long m_totalSwapSpace;

   @Setter
   private long m_freeSwapSpace;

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
      return m_arch;
   }

   public int getAvailableProcessors() {
      return m_availableProcessors;
   }

   public long getCommittedVirtualMemory() {
      return m_committedVirtualMemory;
   }

   public long getFreePhysicalMemory() {
      return m_freePhysicalMemory;
   }

   public long getFreeSwapSpace() {
      return m_freeSwapSpace;
   }

   public String getName() {
      return m_name;
   }

   public long getProcessTime() {
      return m_processTime;
   }

   public double getSystemLoadAverage() {
      return m_systemLoadAverage;
   }

   public long getTotalPhysicalMemory() {
      return m_totalPhysicalMemory;
   }

   public long getTotalSwapSpace() {
      return m_totalSwapSpace;
   }

   public String getVersion() {
      return m_version;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_name == null ? 0 : m_name.hashCode());
      hash = hash * 31 + (m_arch == null ? 0 : m_arch.hashCode());
      hash = hash * 31 + (m_version == null ? 0 : m_version.hashCode());
      hash = hash * 31 + m_availableProcessors;
      hash = hash * 31 + (int) (Double.doubleToLongBits(m_systemLoadAverage) ^ (Double.doubleToLongBits(m_systemLoadAverage) >>> 32));
      hash = hash * 31 + (int) (m_processTime ^ (m_processTime >>> 32));
      hash = hash * 31 + (int) (m_totalPhysicalMemory ^ (m_totalPhysicalMemory >>> 32));
      hash = hash * 31 + (int) (m_freePhysicalMemory ^ (m_freePhysicalMemory >>> 32));
      hash = hash * 31 + (int) (m_committedVirtualMemory ^ (m_committedVirtualMemory >>> 32));
      hash = hash * 31 + (int) (m_totalSwapSpace ^ (m_totalSwapSpace >>> 32));
      hash = hash * 31 + (int) (m_freeSwapSpace ^ (m_freeSwapSpace >>> 32));

      return hash;
   }

   @Override
   public void mergeAttributes(OsInfo other) {
      if (other.getName() != null) {
         m_name = other.getName();
      }

      if (other.getArch() != null) {
         m_arch = other.getArch();
      }

      if (other.getVersion() != null) {
         m_version = other.getVersion();
      }

      m_availableProcessors = other.getAvailableProcessors();

      m_systemLoadAverage = other.getSystemLoadAverage();

      m_processTime = other.getProcessTime();

      m_totalPhysicalMemory = other.getTotalPhysicalMemory();

      m_freePhysicalMemory = other.getFreePhysicalMemory();

      m_committedVirtualMemory = other.getCommittedVirtualMemory();

      m_totalSwapSpace = other.getTotalSwapSpace();

      m_freeSwapSpace = other.getFreeSwapSpace();
   }

}
