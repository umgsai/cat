package com.dianping.cat.status.model.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class MemoryInfo extends BaseEntity<MemoryInfo> {
   @Setter
   private long max;

   @Setter
   private long total;

   @Setter
   private long free;

   @Setter
   private long heapUsage;

   @Setter
   private long nonHeapUsage;

   private List<GcInfo> gcs = new ArrayList<GcInfo>();

   public MemoryInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMemory(this);
   }

   public MemoryInfo addGc(GcInfo gc) {
      gcs.add(gc);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof MemoryInfo) {
         MemoryInfo _o = (MemoryInfo) obj;

         if (getMax() != _o.getMax()) {
            return false;
         }

         if (getTotal() != _o.getTotal()) {
            return false;
         }

         if (getFree() != _o.getFree()) {
            return false;
         }

         if (getHeapUsage() != _o.getHeapUsage()) {
            return false;
         }

         if (getNonHeapUsage() != _o.getNonHeapUsage()) {
            return false;
         }

         if (!equals(getGcs(), _o.getGcs())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public long getFree() {
      return free;
   }

   public List<GcInfo> getGcs() {
      return gcs;
   }

   public long getHeapUsage() {
      return heapUsage;
   }

   public long getMax() {
      return max;
   }

   public long getNonHeapUsage() {
      return nonHeapUsage;
   }

   public long getTotal() {
      return total;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (int) (max ^ (max >>> 32));
      hash = hash * 31 + (int) (total ^ (total >>> 32));
      hash = hash * 31 + (int) (free ^ (free >>> 32));
      hash = hash * 31 + (int) (heapUsage ^ (heapUsage >>> 32));
      hash = hash * 31 + (int) (nonHeapUsage ^ (nonHeapUsage >>> 32));
      for (GcInfo e : gcs) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(MemoryInfo other) {
      max = other.getMax();

      total = other.getTotal();

      free = other.getFree();

      heapUsage = other.getHeapUsage();

      nonHeapUsage = other.getNonHeapUsage();
   }

}
