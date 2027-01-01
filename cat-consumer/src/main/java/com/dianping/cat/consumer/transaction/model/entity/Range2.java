package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_VALUE;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_RANGE2;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Range2 extends BaseEntity<Range2> {
   @Setter
   private int value;

   @Setter
   private int count;

   @Setter
   private double sum;

   @Setter
   private double avg;

   @Setter
   private int fails;

   @Setter
   private double min = 86400000d;

   @Setter
   private double max = -1d;

   @Setter
   private double line95Value;

   @Setter
   private double line99Value;

   @Setter
   private double line999Value;

   @Setter
   private double line90Value;

   private transient Map<Integer, AllDuration> allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Setter
   private transient boolean clearDuration;

   @Setter
   private double line50Value;

   @Setter
   private double line9999Value;

   public Range2() {
   }

   public Range2(int value) {
      this.value = value;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitRange2(this);
   }

   public Range2 addAllDuration(AllDuration allDuration) {
      allDurations.put(allDuration.getValue(), allDuration);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Range2) {
         Range2 _o = (Range2) obj;

         if (getValue() != _o.getValue()) {
            return false;
         }

         return true;
      }

      return false;
   }

   public AllDuration findAllDuration(int value) {
      return allDurations.get(value);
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

   public Map<Integer, AllDuration> getAllDurations() {
      return allDurations;
   }

   public double getAvg() {
      return avg;
   }

   public boolean getClearDuration() {
      return clearDuration;
   }

   public int getCount() {
      return count;
   }

   public int getFails() {
      return fails;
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

   public double getMax() {
      return max;
   }

   public double getMin() {
      return min;
   }

   public double getSum() {
      return sum;
   }

   public int getValue() {
      return value;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + value;

      return hash;
   }

   public Range2 incCount() {
      count++;
      return this;
   }

   public Range2 incCount(int count) {
      this.count += count;
      return this;
   }

   public Range2 incFails() {
      fails++;
      return this;
   }

   public Range2 incFails(int fails) {
      this.fails += fails;
      return this;
   }

   public boolean isClearDuration() {
      return clearDuration;
   }

   @Override
   public void mergeAttributes(Range2 other) {
      assertAttributeEquals(other, ENTITY_RANGE2, ATTR_VALUE, value, other.getValue());

      count = other.getCount();

      sum = other.getSum();

      avg = other.getAvg();

      fails = other.getFails();

      min = other.getMin();

      max = other.getMax();

      line95Value = other.getLine95Value();

      line99Value = other.getLine99Value();

      line999Value = other.getLine999Value();

      line90Value = other.getLine90Value();

      clearDuration = other.getClearDuration();

      line50Value = other.getLine50Value();

      line9999Value = other.getLine9999Value();
   }

   public AllDuration removeAllDuration(int value) {
      return allDurations.remove(value);
   }

}
