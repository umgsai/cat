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

@Accessors(chain = true, prefix = "m_")
public class TransactionType extends BaseEntity<TransactionType> {
   @Setter
   private String m_id;

   @Setter
   private long m_totalCount;

   @Setter
   private long m_failCount;

   @Setter
   private double m_failPercent;

   @Setter
   private double m_min = 86400000d;

   @Setter
   private double m_max = -1d;

   @Setter
   private double m_avg;

   @Setter
   private double m_sum;

   @Setter
   private double m_sum2;

   @Setter
   private double m_std;

   @Setter
   private String m_successMessageUrl;

   @Setter
   private String m_failMessageUrl;

   private Map<String, TransactionName> m_names = new ConcurrentHashMap<String, TransactionName>();

   @Setter
   private double m_tps;

   @Setter
   private double m_line95Value;

   @Setter
   private double m_line99Value;

   @Setter
   private double m_line999Value;

   @Setter
   private double m_line90Value;

   private Map<Integer, Graph2> m_graph2s = new ConcurrentHashMap<Integer, Graph2>();

   private transient Map<Integer, AllDuration> m_allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Setter
   private GraphTrend m_graphTrend;

   private Map<Integer, Range2> m_range2s = new ConcurrentHashMap<Integer, Range2>();

   @Setter
   private double m_line50Value;

   @Setter
   private double m_line9999Value;

   @Setter
   private String m_longestMessageUrl;

   private Map<String, String> m_dynamicAttributes = new LinkedHashMap<String, String>();

   public TransactionType() {
   }

   public TransactionType(String id) {
      m_id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitType(this);
   }

   public TransactionType addAllDuration(AllDuration allDuration) {
      m_allDurations.put(allDuration.getValue(), allDuration);
      return this;
   }

   public TransactionType addGraph2(Graph2 graph2) {
      m_graph2s.put(graph2.getDuration(), graph2);
      return this;
   }

   public TransactionType addName(TransactionName name) {
      m_names.put(name.getId(), name);
      return this;
   }

   public TransactionType addRange2(Range2 range2) {
      m_range2s.put(range2.getValue(), range2);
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
      return m_allDurations.get(value);
   }

   public Graph2 findGraph2(int duration) {
      return m_graph2s.get(duration);
   }

   public TransactionName findName(String id) {
      return m_names.get(id);
   }

   public Range2 findRange2(int value) {
      return m_range2s.get(value);
   }

   public AllDuration findOrCreateAllDuration(int value) {
      AllDuration allDuration = m_allDurations.get(value);

      if (allDuration == null) {
         synchronized (m_allDurations) {
            allDuration = m_allDurations.get(value);

            if (allDuration == null) {
               allDuration = new AllDuration(value);
               m_allDurations.put(value, allDuration);
            }
         }
      }

      return allDuration;
   }

   public Graph2 findOrCreateGraph2(int duration) {
      Graph2 graph2 = m_graph2s.get(duration);

      if (graph2 == null) {
         synchronized (m_graph2s) {
            graph2 = m_graph2s.get(duration);

            if (graph2 == null) {
               graph2 = new Graph2(duration);
               m_graph2s.put(duration, graph2);
            }
         }
      }

      return graph2;
   }

   public TransactionName findOrCreateName(String id) {
      TransactionName name = m_names.get(id);

      if (name == null) {
         synchronized (m_names) {
            name = m_names.get(id);

            if (name == null) {
               name = new TransactionName(id);
               m_names.put(id, name);
            }
         }
      }

      return name;
   }

   public Range2 findOrCreateRange2(int value) {
      Range2 range2 = m_range2s.get(value);

      if (range2 == null) {
         synchronized (m_range2s) {
            range2 = m_range2s.get(value);

            if (range2 == null) {
               range2 = new Range2(value);
               m_range2s.put(value, range2);
            }
         }
      }

      return range2;
   }

   public String getDynamicAttribute(String name) {
      return m_dynamicAttributes.get(name);
   }

   public Map<String, String> getDynamicAttributes() {
      return m_dynamicAttributes;
   }

   public Map<Integer, AllDuration> getAllDurations() {
      return m_allDurations;
   }

   public double getAvg() {
      return m_avg;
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

   public Map<Integer, Graph2> getGraph2s() {
      return m_graph2s;
   }

   public GraphTrend getGraphTrend() {
      return m_graphTrend;
   }

   public String getId() {
      return m_id;
   }

   public double getLine50Value() {
      return m_line50Value;
   }

   public double getLine90Value() {
      return m_line90Value;
   }

   public double getLine95Value() {
      return m_line95Value;
   }

   public double getLine9999Value() {
      return m_line9999Value;
   }

   public double getLine999Value() {
      return m_line999Value;
   }

   public double getLine99Value() {
      return m_line99Value;
   }

   public String getLongestMessageUrl() {
      return m_longestMessageUrl;
   }

   public double getMax() {
      return m_max;
   }

   public double getMin() {
      return m_min;
   }

   public Map<String, TransactionName> getNames() {
      return m_names;
   }

   public Map<Integer, Range2> getRange2s() {
      return m_range2s;
   }

   public double getStd() {
      return m_std;
   }

   public String getSuccessMessageUrl() {
      return m_successMessageUrl;
   }

   public double getSum() {
      return m_sum;
   }

   public double getSum2() {
      return m_sum2;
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

   public TransactionType incFailCount() {
      m_failCount++;
      return this;
   }

   public TransactionType incFailCount(long failCount) {
      m_failCount += failCount;
      return this;
   }

   public TransactionType incTotalCount() {
      m_totalCount++;
      return this;
   }

   public TransactionType incTotalCount(long totalCount) {
      m_totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(TransactionType other) {
      assertAttributeEquals(other, ENTITY_TYPE, ATTR_ID, m_id, other.getId());

      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         m_dynamicAttributes.put(e.getKey(), e.getValue());
      }

      m_totalCount = other.getTotalCount();

      m_failCount = other.getFailCount();

      m_failPercent = other.getFailPercent();

      m_min = other.getMin();

      m_max = other.getMax();

      m_avg = other.getAvg();

      m_sum = other.getSum();

      m_sum2 = other.getSum2();

      m_std = other.getStd();

      m_tps = other.getTps();

      m_line95Value = other.getLine95Value();

      m_line99Value = other.getLine99Value();

      m_line999Value = other.getLine999Value();

      m_line90Value = other.getLine90Value();

      m_line50Value = other.getLine50Value();

      m_line9999Value = other.getLine9999Value();
   }

   public AllDuration removeAllDuration(int value) {
      return m_allDurations.remove(value);
   }

   public Graph2 removeGraph2(int duration) {
      return m_graph2s.remove(duration);
   }

   public TransactionName removeName(String id) {
      return m_names.remove(id);
   }

   public Range2 removeRange2(int value) {
      return m_range2s.remove(value);
   }

   public void setDynamicAttribute(String name, String value) {
      m_dynamicAttributes.put(name, value);
   }

}
