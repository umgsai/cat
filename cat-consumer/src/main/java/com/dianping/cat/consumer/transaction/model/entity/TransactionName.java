package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_NAME;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TransactionName extends BaseEntity<TransactionName> {
   @Setter
   private String id;

   @Setter
   private long totalCount;

   @Setter
   private long failCount;

   @Setter
   private double failPercent;

   @Setter
   private double min = 86400000d;

   @Setter
   private double max = -1d;

   @Setter
   private double avg;

   @Setter
   private double sum;

   @Setter
   private double sum2;

   @Setter
   private double std;

   @Setter
   private String successMessageUrl;

   @Setter
   private String failMessageUrl;

   private Map<Integer, Range> ranges = new ConcurrentHashMap<Integer, Range>();

   private Map<Integer, Duration> durations = new ConcurrentHashMap<Integer, Duration>();

   @Setter
   private transient double totalPercent;

   @Setter
   private double tps;

   @Setter
   private double line95Value;

   @Setter
   private double line99Value;

   @Setter
   private double line999Value;

   @Setter
   private double line90Value;

   private Map<Integer, Graph> graphs = new ConcurrentHashMap<Integer, Graph>();

   private transient Map<Integer, AllDuration> allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Setter
   private GraphTrend graphTrend;

   private Map<String, StatusCode> statusCodes = new ConcurrentHashMap<String, StatusCode>();

   @Setter
   private double line50Value;

   @Setter
   private double line9999Value;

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

   public Map<Integer, AllDuration> getAllDurations() {
      return allDurations;
   }

   public double getAvg() {
      return avg;
   }

   public Map<Integer, Duration> getDurations() {
      return durations;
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

   public Map<Integer, Graph> getGraphs() {
      return graphs;
   }

   public GraphTrend getGraphTrend() {
      return graphTrend;
   }

   public String getId() {
      return id;
   }

   public double getLine50Value() {
      return line50Value;
   }

   public double getLine90Value() {
      return line90Value;
   }

   public double getLine95Value() {
      return line95Value;
   }

   public double getLine9999Value() {
      return line9999Value;
   }

   public double getLine999Value() {
      return line999Value;
   }

   public double getLine99Value() {
      return line99Value;
   }

   public String getLongestMessageUrl() {
      return longestMessageUrl;
   }

   public double getMax() {
      return max;
   }

   public double getMin() {
      return min;
   }

   public Map<Integer, Range> getRanges() {
      return ranges;
   }

   public Map<String, StatusCode> getStatusCodes() {
      return statusCodes;
   }

   public double getStd() {
      return std;
   }

   public String getSuccessMessageUrl() {
      return successMessageUrl;
   }

   public double getSum() {
      return sum;
   }

   public double getSum2() {
      return sum2;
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
