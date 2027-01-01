package com.dianping.cat.consumer.event.model.entity;

import static com.dianping.cat.consumer.event.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.event.model.Constants.ENTITY_NAME;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.event.model.BaseEntity;
import com.dianping.cat.consumer.event.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class EventName extends BaseEntity<EventName> {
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

   private Map<Integer, Range> ranges = new ConcurrentHashMap<Integer, Range>();

   @Setter
   private double tps;

   @Setter
   private transient double totalPercent;

   @Setter
   private GraphTrend graphTrend;

   private Map<String, StatusCode> statusCodes = new ConcurrentHashMap<String, StatusCode>();

   public EventName() {
   }

   public EventName(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitName(this);
   }

   public EventName addRange(Range range) {
      ranges.put(range.getValue(), range);
      return this;
   }

   public EventName addStatusCode(StatusCode statusCode) {
      statusCodes.put(statusCode.getId(), statusCode);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof EventName) {
         EventName _o = (EventName) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Range findRange(Integer value) {
      return ranges.get(value);
   }

   public StatusCode findStatusCode(String id) {
      return statusCodes.get(id);
   }

   public Range findOrCreateRange(Integer value) {
      Range range = ranges.get(value);

      if (range == null) {
         synchronized (ranges) {
            range = ranges.get(value);

            if (range == null) {
               range = new Range(value);
               ranges.put(value, range);
            }
         }
      }

      return range;
   }

   public StatusCode findOrCreateStatusCode(String id) {
      StatusCode statusCode = statusCodes.get(id);

      if (statusCode == null) {
         synchronized (statusCodes) {
            statusCode = statusCodes.get(id);

            if (statusCode == null) {
               statusCode = new StatusCode(id);
               statusCodes.put(id, statusCode);
            }
         }
      }

      return statusCode;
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

   public Map<Integer, Range> getRanges() {
      return ranges;
   }

   public Map<String, StatusCode> getStatusCodes() {
      return statusCodes;
   }

   public String getSuccessMessageUrl() {
      return successMessageUrl;
   }

   public long getTotalCount() {
      return totalCount;
   }

   public double getTotalPercent() {
      return totalPercent;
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

   public EventName incFailCount() {
      failCount++;
      return this;
   }

   public EventName incFailCount(long failCount) {
      this.failCount += failCount;
      return this;
   }

   public EventName incTotalCount() {
      totalCount++;
      return this;
   }

   public EventName incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(EventName other) {
      assertAttributeEquals(other, ENTITY_NAME, ATTR_ID, id, other.getId());

      totalCount = other.getTotalCount();

      failCount = other.getFailCount();

      failPercent = other.getFailPercent();

      tps = other.getTps();

      totalPercent = other.getTotalPercent();
   }

   public Range removeRange(Integer value) {
      return ranges.remove(value);
   }

   public StatusCode removeStatusCode(String id) {
      return statusCodes.remove(id);
   }

}
