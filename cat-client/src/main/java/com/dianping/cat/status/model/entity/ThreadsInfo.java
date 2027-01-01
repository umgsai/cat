package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class ThreadsInfo extends BaseEntity<ThreadsInfo> {
   @Setter
   private int m_count;

   @Setter
   private int m_daemonCount;

   @Setter
   private int m_peekCount;

   @Setter
   private int m_totalStartedCount;

   @Setter
   private int m_catThreadCount;

   @Setter
   private int m_pigeonThreadCount;

   @Setter
   private int m_httpThreadCount;

   @Setter
   private String m_dump;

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

   public int getCatThreadCount() {
      return m_catThreadCount;
   }

   public int getCount() {
      return m_count;
   }

   public int getDaemonCount() {
      return m_daemonCount;
   }

   public String getDump() {
      return m_dump;
   }

   public int getHttpThreadCount() {
      return m_httpThreadCount;
   }

   public int getPeekCount() {
      return m_peekCount;
   }

   public int getPigeonThreadCount() {
      return m_pigeonThreadCount;
   }

   public int getTotalStartedCount() {
      return m_totalStartedCount;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + m_count;
      hash = hash * 31 + m_daemonCount;
      hash = hash * 31 + m_peekCount;
      hash = hash * 31 + m_totalStartedCount;
      hash = hash * 31 + m_catThreadCount;
      hash = hash * 31 + m_pigeonThreadCount;
      hash = hash * 31 + m_httpThreadCount;
      hash = hash * 31 + (m_dump == null ? 0 : m_dump.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ThreadsInfo other) {
      m_count = other.getCount();

      m_daemonCount = other.getDaemonCount();

      m_peekCount = other.getPeekCount();

      m_totalStartedCount = other.getTotalStartedCount();

      m_catThreadCount = other.getCatThreadCount();

      m_pigeonThreadCount = other.getPigeonThreadCount();

      m_httpThreadCount = other.getHttpThreadCount();
   }

}
