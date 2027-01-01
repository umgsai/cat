package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_TYPE;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TransactionType extends BaseEntity<TransactionType> {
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

   private Map<String, TransactionName> names = new ConcurrentHashMap<String, TransactionName>();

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

   private Map<Integer, Graph2> graph2s = new ConcurrentHashMap<Integer, Graph2>();

   private transient Map<Integer, AllDuration> allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Setter
   private GraphTrend graphTrend;

   private Map<Integer, Range2> range2s = new ConcurrentHashMap<Integer, Range2>();

   @Setter
   private double line50Value;

   @Setter
   private double line9999Value;

   @Setter
   private String longestMessageUrl;

   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public TransactionType() {
   }

   public TransactionType(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitType(this);
   }

   public TransactionType addAllDuration(AllDuration allDuration) {
      allDurations.put(allDuration.getValue(), allDuration);
      return this;
   }

   public TransactionType addGraph2(Graph2 graph2) {
      graph2s.put(graph2.getDuration(), graph2);
      return this;
   }

   public TransactionType addName(TransactionName name) {
      names.put(name.getId(), name);
      return this;
   }

   public TransactionType addRange2(Range2 range2) {
      range2s.put(range2.getValue(), range2);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof TransactionType) {
         TransactionType _o = (TransactionType) obj;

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

   public Graph2 findGraph2(int duration) {
      return graph2s.get(duration);
   }

   public TransactionName findName(String id) {
      return names.get(id);
   }

   public Range2 findRange2(int value) {
      return range2s.get(value);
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

   public Graph2 findOrCreateGraph2(int duration) {
      Graph2 graph2 = graph2s.get(duration);

      if (graph2 == null) {
         synchronized (graph2s) {
            graph2 = graph2s.get(duration);

            if (graph2 == null) {
               graph2 = new Graph2(duration);
               graph2s.put(duration, graph2);
            }
         }
      }

      return graph2;
   }

   public TransactionName findOrCreateName(String id) {
      TransactionName name = names.get(id);

      if (name == null) {
         synchronized (names) {
            name = names.get(id);

            if (name == null) {
               name = new TransactionName(id);
               names.put(id, name);
            }
         }
      }

      return name;
   }

   public Range2 findOrCreateRange2(int value) {
      Range2 range2 = range2s.get(value);

      if (range2 == null) {
         synchronized (range2s) {
            range2 = range2s.get(value);

            if (range2 == null) {
               range2 = new Range2(value);
               range2s.put(value, range2);
            }
         }
      }

      return range2;
   }

   public String getDynamicAttribute(String name) {
      return dynamicAttributes.get(name);
   }

   public Map<String, String> getDynamicAttributes() {
      return dynamicAttributes;
   }

   public Map<Integer, AllDuration> getAllDurations() {
      return allDurations;
   }

   public double getAvg() {
      return avg;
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

   public Map<Integer, Graph2> getGraph2s() {
      return graph2s;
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

   public Map<String, TransactionName> getNames() {
      return names;
   }

   public Map<Integer, Range2> getRange2s() {
      return range2s;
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

   public double getTps() {
      return tps;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public TransactionType incFailCount() {
      failCount++;
      return this;
   }

   public TransactionType incFailCount(long failCount) {
      this.failCount += failCount;
      return this;
   }

   public TransactionType incTotalCount() {
      totalCount++;
      return this;
   }

   public TransactionType incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(TransactionType other) {
      assertAttributeEquals(other, ENTITY_TYPE, ATTR_ID, id, other.getId());

      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

      totalCount = other.getTotalCount();

      failCount = other.getFailCount();

      failPercent = other.getFailPercent();

      min = other.getMin();

      max = other.getMax();

      avg = other.getAvg();

      sum = other.getSum();

      sum2 = other.getSum2();

      std = other.getStd();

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

   public Graph2 removeGraph2(int duration) {
      return graph2s.remove(duration);
   }

   public TransactionName removeName(String id) {
      return names.remove(id);
   }

   public Range2 removeRange2(int value) {
      return range2s.remove(value);
   }

   public void setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
   }

}
