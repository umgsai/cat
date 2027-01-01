package com.dianping.cat.consumer.transaction.model.entity;

import static com.dianping.cat.consumer.transaction.model.Constants.ATTR_VALUE;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_RANGE2;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.dianping.cat.consumer.transaction.model.BaseEntity;
import com.dianping.cat.consumer.transaction.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class Range2 extends BaseEntity<Range2> {
   @Getter
   @Setter
   private int value;

   @Getter
   @Setter
   private int count;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private int fails;

   @Getter
   @Setter
   private double min = 86400000d;

   @Getter
   @Setter
   private double max = -1d;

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
   private transient Map<Integer, AllDuration> allDurations = new ConcurrentHashMap<Integer, AllDuration>();

   @Getter
   @Setter
   private transient boolean clearDuration;

   @Getter
   @Setter
   private double line50Value;

   @Getter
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

   @Tolerate
   public boolean getClearDuration() {
      return clearDuration;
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
