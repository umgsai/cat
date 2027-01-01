package com.dianping.cat.consumer.problem.model.entity;

import static com.dianping.cat.consumer.problem.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_ENTITY;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Entity extends BaseEntity<Entity> {
   @Setter
   private String id;

   @Setter
   private String type;

   @Setter
   private String status;

   private Map<String, JavaThread> threads = new LinkedHashMap<String, JavaThread>();

   private Map<Integer, Duration> durations = new LinkedHashMap<Integer, Duration>();

   @Setter
   private GraphTrend graphTrend;

   public Entity() {
   }

   public Entity(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitEntity(this);
   }

   public Entity addDuration(Duration duration) {
      durations.put(duration.getValue(), duration);
      return this;
   }

   public Entity addThread(JavaThread thread) {
      threads.put(thread.getId(), thread);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Entity) {
         Entity _o = (Entity) obj;

         if (!equals(getId(), _o.getId())) {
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

   public GraphTrend getGraphTrend() {
      return graphTrend;
   }

   public String getId() {
      return id;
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

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Entity other) {
      assertAttributeEquals(other, ENTITY_ENTITY, ATTR_ID, id, other.getId());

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
