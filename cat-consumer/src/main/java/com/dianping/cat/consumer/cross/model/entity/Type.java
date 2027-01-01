package com.dianping.cat.consumer.cross.model.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.cross.model.BaseEntity;
import com.dianping.cat.consumer.cross.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Type extends BaseEntity<Type> {
   @Setter
   private String id;

   @Setter
   private long totalCount;

   @Setter
   private int failCount;

   @Setter
   private double failPercent;

   @Setter
   private double avg;

   @Setter
   private double sum;

   @Setter
   private double tps;

   private Map<String, Name> names = new LinkedHashMap<String, Name>();

   public Type() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitType(this);
   }

   public Type addName(Name name) {
      names.put(name.getId(), name);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Type) {
         Type _o = (Type) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (getTotalCount() != _o.getTotalCount()) {
            return false;
         }

         if (getFailCount() != _o.getFailCount()) {
            return false;
         }

         if (getFailPercent() != _o.getFailPercent()) {
            return false;
         }

         if (getAvg() != _o.getAvg()) {
            return false;
         }

         if (getSum() != _o.getSum()) {
            return false;
         }

         if (getTps() != _o.getTps()) {
            return false;
         }

         if (!equals(getNames(), _o.getNames())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Name findName(String id) {
      return names.get(id);
   }

   public Name findOrCreateName(String id) {
      Name name = names.get(id);

      if (name == null) {
         synchronized (names) {
            name = names.get(id);

            if (name == null) {
               name = new Name(id);
               names.put(id, name);
            }
         }
      }

      return name;
   }

   public double getAvg() {
      return avg;
   }

   public int getFailCount() {
      return failCount;
   }

   public double getFailPercent() {
      return failPercent;
   }

   public String getId() {
      return id;
   }

   public Map<String, Name> getNames() {
      return names;
   }

   public double getSum() {
      return sum;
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
      hash = hash * 31 + (int) (totalCount ^ (totalCount >>> 32));
      hash = hash * 31 + failCount;
      hash = hash * 31 + (int) (Double.doubleToLongBits(failPercent) ^ (Double.doubleToLongBits(failPercent) >>> 32));
      hash = hash * 31 + (int) (Double.doubleToLongBits(avg) ^ (Double.doubleToLongBits(avg) >>> 32));
      hash = hash * 31 + (int) (Double.doubleToLongBits(sum) ^ (Double.doubleToLongBits(sum) >>> 32));
      hash = hash * 31 + (int) (Double.doubleToLongBits(tps) ^ (Double.doubleToLongBits(tps) >>> 32));
      hash = hash * 31 + (names == null ? 0 : names.hashCode());

      return hash;
   }

   public Type incFailCount() {
      failCount++;
      return this;
   }

   public Type incFailCount(int failCount) {
      this.failCount += failCount;
      return this;
   }

   public Type incTotalCount() {
      totalCount++;
      return this;
   }

   public Type incTotalCount(long totalCount) {
      this.totalCount += totalCount;
      return this;
   }

   @Override
   public void mergeAttributes(Type other) {
      if (other.getId() != null) {
         id = other.getId();
      }

      totalCount = other.getTotalCount();

      failCount = other.getFailCount();

      failPercent = other.getFailPercent();

      avg = other.getAvg();

      sum = other.getSum();

      tps = other.getTps();
   }

   public Name removeName(String id) {
      return names.remove(id);
   }

}
