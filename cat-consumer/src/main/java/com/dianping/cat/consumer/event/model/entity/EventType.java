package com.dianping.cat.consumer.event.model.entity;

import static com.dianping.cat.consumer.event.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.event.model.Constants.ENTITY_TYPE;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.event.model.BaseEntity;
import com.dianping.cat.consumer.event.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class EventType extends BaseEntity<EventType> {
   @Setter
   private String m_id;

   @Setter
   private long m_totalCount;

   @Setter
   private long m_failCount;

   @Setter
   private double m_failPercent;

   @Setter
   private String m_successMessageUrl;

   @Setter
   private String m_failMessageUrl;

   private Map<String, EventName> m_names = new ConcurrentHashMap<String, EventName>();

   @Setter
   private double m_tps;

   @Setter
   private GraphTrend m_graphTrend;

   public EventType() {
   }

   public EventType(String id) {
      m_id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitType(this);
   }

   public EventType addName(EventName name) {
      m_names.put(name.getId(), name);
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
      return m_names.get(id);
   }

   public EventName findOrCreateName(String id) {
      EventName name = m_names.get(id);

      if (name == null) {
         synchronized (m_names) {
            name = m_names.get(id);

            if (name == null) {
               name = new EventName(id);
               m_names.put(id, name);
            }
         }
      }

      return name;
   }

   public long getFailCount() {
      return m_failCount;
   }

   public String getFailMessageUrl() {
      return m_failMessageUrl;
   }

   public double getFailPercent() {
      return m_failPercent;
   }

   public GraphTrend getGraphTrend() {
      return m_graphTrend;
   }

   public String getId() {
      return m_id;
   }

   public Map<String, EventName> getNames() {
      return m_names;
   }

   public String getSuccessMessageUrl() {
      return m_successMessageUrl;
   }

   public long getTotalCount() {
      return m_totalCount;
   }

   public double getTps() {
      return m_tps;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   public EventType incFailCount() {
      m_failCount++;
      return this;
   }

   public EventType incFailCount(long failCount) {
      m_failCount += failCount;
      return this;
   }

   public EventType incTotalCount() {
      m_totalCount++;
      return this;
   }

   public EventType incTotalCount(long totalCount) {
      m_totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(EventType other) {
      assertAttributeEquals(other, ENTITY_TYPE, ATTR_ID, m_id, other.getId());

      m_totalCount = other.getTotalCount();

      m_failCount = other.getFailCount();

      m_failPercent = other.getFailPercent();

      m_tps = other.getTps();
   }

   public EventName removeName(String id) {
      return m_names.remove(id);
   }

}
