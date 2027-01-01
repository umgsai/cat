package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_TYPE;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class TransactionType extends BaseEntity<TransactionType> {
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
   private Map<String, TransactionName> names = new ConcurrentHashMap<String, TransactionName>();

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
   private Map<Integer, Graph2> graph2s = new ConcurrentHashMap<Integer, Graph2>();

   @Getter
   private transient Map<Integer, AllDuration> allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Getter
   @Setter
   private GraphTrend graphTrend;

   @Getter
   private Map<Integer, Range2> range2s = new ConcurrentHashMap<Integer, Range2>();

   @Getter
   @Setter
   private double line50Value;

   @Getter
   @Setter
   private double line9999Value;

   @Getter
   @Setter
   private String longestMessageUrl;

   @Getter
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
