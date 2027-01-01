package com.dianping.cat.consumer.problem.model.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Entry extends BaseEntity<Entry> {
   @Setter
   private String type;

   @Setter
   private String status;

   private Map<Integer, Duration> durations = new LinkedHashMap<Integer, Duration>();

   private Map<String, JavaThread> threads = new LinkedHashMap<String, JavaThread>();

   public Entry() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitEntry(this);
   }

   public Entry addDuration(Duration duration) {
      durations.put(duration.getValue(), duration);
      return this;
   }

   public Entry addThread(JavaThread thread) {
      threads.put(thread.getId(), thread);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Entry) {
         Entry _o = (Entry) obj;

         if (!equals(getType(), _o.getType())) {
            return false;
         }

         if (!equals(getStatus(), _o.getStatus())) {
            return false;
         }

         if (!equals(getDurations(), _o.getDurations())) {
            return false;
         }

         if (!equals(getThreads(), _o.getThreads())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Duration findDuration(int value) {
      return durations.get(value);
   }

   public JavaThread findThread(String id) {
      return threads.get(id);
   }

   public Duration findOrCreateDuration(int value) {
      Duration duration = durations.get(value);

      if (duration == null) {
         synchronized (durations) {
            duration = durations.get(value);

            if (duration == null) {
               duration = new Duration(value);
               durations.put(value, duration);
            }
         }
      }

      return duration;
   }

   public JavaThread findOrCreateThread(String id) {
      JavaThread thread = threads.get(id);

      if (thread == null) {
         synchronized (threads) {
            thread = threads.get(id);

            if (thread == null) {
               thread = new JavaThread(id);
               threads.put(id, thread);
            }
         }
      }

      return thread;
   }

   public Map<Integer, Duration> getDurations() {
      return durations;
   }

   public String getStatus() {
      return status;
   }

   public Map<String, JavaThread> getThreads() {
      return threads;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (type == null ? 0 : type.hashCode());
      hash = hash * 31 + (status == null ? 0 : status.hashCode());
      hash = hash * 31 + (durations == null ? 0 : durations.hashCode());
      hash = hash * 31 + (threads == null ? 0 : threads.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Entry other) {
      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getStatus() != null) {
         status = other.getStatus();
      }
   }

   public Duration removeDuration(int value) {
      return durations.remove(value);
   }

   public JavaThread removeThread(String id) {
      return threads.remove(id);
   }

}
