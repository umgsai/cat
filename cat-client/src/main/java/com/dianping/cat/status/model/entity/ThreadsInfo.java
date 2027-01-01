package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ThreadsInfo extends BaseEntity<ThreadsInfo> {
   @Getter
   @Setter
   private int count;

   @Getter
   @Setter
   private int daemonCount;

   @Getter
   @Setter
   private int peekCount;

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
   private String dump;

   public ThreadsInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitThread(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ThreadsInfo) {
         ThreadsInfo _o = (ThreadsInfo) obj;

         if (getCount() != _o.getCount()) {
            return false;
         }

         if (getDaemonCount() != _o.getDaemonCount()) {
            return false;
         }

         if (getPeekCount() != _o.getPeekCount()) {
            return false;
         }

         if (getTotalStartedCount() != _o.getTotalStartedCount()) {
            return false;
         }

         if (getCatThreadCount() != _o.getCatThreadCount()) {
            return false;
         }

         if (getPigeonThreadCount() != _o.getPigeonThreadCount()) {
            return false;
         }

         if (getHttpThreadCount() != _o.getHttpThreadCount()) {
            return false;
         }

         if (!equals(getDump(), _o.getDump())) {
            return false;
         }


         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + count;
      hash = hash * 31 + daemonCount;
      hash = hash * 31 + peekCount;
      hash = hash * 31 + totalStartedCount;
      hash = hash * 31 + catThreadCount;
      hash = hash * 31 + pigeonThreadCount;
      hash = hash * 31 + httpThreadCount;
      hash = hash * 31 + (dump == null ? 0 : dump.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ThreadsInfo other) {
      count = other.getCount();

      daemonCount = other.getDaemonCount();

      peekCount = other.getPeekCount();

      totalStartedCount = other.getTotalStartedCount();

      catThreadCount = other.getCatThreadCount();

      pigeonThreadCount = other.getPigeonThreadCount();

      httpThreadCount = other.getHttpThreadCount();
   }

}
