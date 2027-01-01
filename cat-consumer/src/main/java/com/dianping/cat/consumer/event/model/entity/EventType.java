package com.dianping.cat.consumer.event.model.entity;

import static com.dianping.cat.consumer.event.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.event.model.Constants.ENTITY_TYPE;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.event.model.BaseEntity;
import com.dianping.cat.consumer.event.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class EventType extends BaseEntity<EventType> {
   @Setter
   private String id;

   @Setter
   private long totalCount;

   @Setter
   private long failCount;

   @Setter
   private double failPercent;

   @Setter
   private String successMessageUrl;

   @Setter
   private String failMessageUrl;

   private Map<String, EventName> names = new ConcurrentHashMap<String, EventName>();

   @Setter
   private double tps;

   @Setter
   private GraphTrend graphTrend;

   public EventType() {
   }

   public EventType(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitType(this);
   }

   public EventType addName(EventName name) {
      names.put(name.getId(), name);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof EventType) {
         EventType _o = (EventType) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public EventName findName(String id) {
      return names.get(id);
   }

   public EventName findOrCreateName(String id) {
      EventName name = names.get(id);

      if (name == null) {
         synchronized (names) {
            name = names.get(id);

            if (name == null) {
               name = new EventName(id);
               names.put(id, name);
            }
         }
      }

      return name;
   }

   public long getFailCount() {
      return failCount;
   }

   public String getFailMessageUrl() {
      return failMessageUrl;
   }

   public double getFailPercent() {
      return failPercent;
   }

   public GraphTrend getGraphTrend() {
      return graphTrend;
   }

   public String getId() {
      return id;
   }

   public Map<String, EventName> getNames() {
      return names;
   }

   public String getSuccessMessageUrl() {
      return successMessageUrl;
   }

   public long getTotalCount() {
      return totalCount;
   }

   public double getTps() {
      return tps;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public EventType incFailCount() {
      failCount++;
      return this;
   }

   public EventType incFailCount(long failCount) {
      this.failCount += failCount;
      return this;
   }

   public EventType incTotalCount() {
      totalCount++;
      return this;
   }

   public EventType incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(EventType other) {
      assertAttributeEquals(other, ENTITY_TYPE, ATTR_ID, id, other.getId());

      totalCount = other.getTotalCount();

      failCount = other.getFailCount();

      failPercent = other.getFailPercent();

      tps = other.getTps();
   }

   public EventName removeName(String id) {
      return names.remove(id);
   }

}
