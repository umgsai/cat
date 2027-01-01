package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_NAME;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TransactionName extends BaseEntity<TransactionName> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private long totalCount;

   @Getter
   @Setter
   private long failCount;

   @Getter
   @Setter
   private double failPercent;

   @Getter
   @Setter
   private double min = 86400000d;

   @Getter
   @Setter
   private double max = -1d;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private double sum2;

   @Getter
   @Setter
   private double std;

   @Getter
   @Setter
   private String successMessageUrl;

   @Getter
   @Setter
   private String failMessageUrl;

   @Getter
   private Map<Integer, Range> ranges = new ConcurrentHashMap<Integer, Range>();

   @Getter
   private Map<Integer, Duration> durations = new ConcurrentHashMap<Integer, Duration>();

   @Getter
   @Setter
   private transient double totalPercent;

   @Getter
   @Setter
   private double tps;

   @Getter
   @Setter
   private double line95Value;

   @Getter
   @Setter
   private double line99Value;

   @Getter
   @Setter
   private double line999Value;

   @Getter
   @Setter
   private double line90Value;

   @Getter
   private Map<Integer, Graph> graphs = new ConcurrentHashMap<Integer, Graph>();

   @Getter
   private transient Map<Integer, AllDuration> allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Getter
   @Setter
   private GraphTrend graphTrend;

   @Getter
   private Map<String, StatusCode> statusCodes = new ConcurrentHashMap<String, StatusCode>();

   @Getter
   @Setter
   private double line50Value;

   @Getter
   @Setter
   private double line9999Value;

   @Getter
   @Setter
   private String longestMessageUrl;

   public TransactionName() {
   }

   public TransactionName(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitName(this);
   }

   public TransactionName addAllDuration(AllDuration allDuration) {
      allDurations.put(allDuration.getValue(), allDuration);
      return this;
   }

   public TransactionName addDuration(Duration duration) {
      durations.put(duration.getValue(), duration);
      return this;
   }

   public TransactionName addGraph(Graph graph) {
      graphs.put(graph.getDuration(), graph);
      return this;
   }

   public TransactionName addRange(Range range) {
      ranges.put(range.getValue(), range);
      return this;
   }

   public TransactionName addStatusCode(StatusCode statusCode) {
      statusCodes.put(statusCode.getId(), statusCode);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TransactionName) {
         TransactionName _o = (TransactionName) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public AllDuration findAllDuration(int value) {
      return allDurations.get(value);
   }

   public Duration findDuration(int value) {
      return durations.get(value);
   }

   public Graph findGraph(int duration) {
      return graphs.get(duration);
   }

   public Range findRange(int value) {
      return ranges.get(value);
   }

   public StatusCode findStatusCode(String id) {
      return statusCodes.get(id);
   }

   public AllDuration findOrCreateAllDuration(int value) {
      AllDuration allDuration = allDurations.get(value);

      if (allDuration == null) {
         synchronized (allDurations) {
            allDuration = allDurations.get(value);

            if (allDuration == null) {
               allDuration = new AllDuration(value);
               allDurations.put(value, allDuration);
            }
         }
      }

      return allDuration;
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

   public Graph findOrCreateGraph(int duration) {
      Graph graph = graphs.get(duration);

      if (graph == null) {
         synchronized (graphs) {
            graph = graphs.get(duration);

            if (graph == null) {
               graph = new Graph(duration);
               graphs.put(duration, graph);
            }
         }
      }

      return graph;
   }

   public Range findOrCreateRange(int value) {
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

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public TransactionName incFailCount() {
      failCount++;
      return this;
   }

   public TransactionName incFailCount(long failCount) {
      this.failCount += failCount;
      return this;
   }

   public TransactionName incTotalCount() {
      totalCount++;
      return this;
   }

   public TransactionName incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(TransactionName other) {
      assertAttributeEquals(other, ENTITY_NAME, ATTR_ID, id, other.getId());

      totalCount = other.getTotalCount();

      failCount = other.getFailCount();

      failPercent = other.getFailPercent();

      min = other.getMin();

      max = other.getMax();

      avg = other.getAvg();

      sum = other.getSum();

      sum2 = other.getSum2();

      std = other.getStd();

      totalPercent = other.getTotalPercent();

      tps = other.getTps();

      line95Value = other.getLine95Value();

      line99Value = other.getLine99Value();

      line999Value = other.getLine999Value();

      line90Value = other.getLine90Value();

      line50Value = other.getLine50Value();

      line9999Value = other.getLine9999Value();
   }

   public AllDuration removeAllDuration(int value) {
      return allDurations.remove(value);
   }

   public Duration removeDuration(int value) {
      return durations.remove(value);
   }

   public Graph removeGraph(int duration) {
      return graphs.remove(duration);
   }

   public Range removeRange(int value) {
      return ranges.remove(value);
   }

   public StatusCode removeStatusCode(String id) {
      return statusCodes.remove(id);
   }

}
