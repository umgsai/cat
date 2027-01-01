package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_OPERATION;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Operation extends BaseEntity<Operation> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private long count;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private long error;

   @Getter
   @Setter
   private long longCount;

   @Getter
   private Map<Integer, Segment> segments = new LinkedHashMap<Integer, Segment>();

   public Operation() {
   }

   public Operation(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitOperation(this);
   }

   public Operation addSegment(Segment segment) {
      segments.put(segment.getId(), segment);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Operation) {
         Operation _o = (Operation) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Segment findSegment(int id) {
      return segments.get(id);
   }

   public Segment findOrCreateSegment(int id) {
      Segment segment = segments.get(id);

      if (segment == null) {
         synchronized (segments) {
            segment = segments.get(id);

            if (segment == null) {
               segment = new Segment(id);
               segments.put(id, segment);
            }
         }
      }

      return segment;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Operation incCount() {
      count++;
      return this;
   }

   public Operation incCount(long count) {
      this.count += count;
      return this;
   }

   public Operation incError() {
      error++;
      return this;
   }

   public Operation incError(long error) {
      this.error += error;
      return this;
   }

   public Operation incLongCount() {
      longCount++;
      return this;
   }

   public Operation incLongCount(long longCount) {
      this.longCount += longCount;
      return this;
   }

   public Operation incSum() {
      sum++;
      return this;
   }

   public Operation incSum(double sum) {
      this.sum += sum;
      return this;
   }

   @Override
   public void mergeAttributes(Operation other) {
      assertAttributeEquals(other, ENTITY_OPERATION, ATTR_ID, id, other.getId());

      count = other.getCount();

      avg = other.getAvg();

      sum = other.getSum();

      error = other.getError();

      longCount = other.getLongCount();
   }

   public Segment removeSegment(int id) {
      return segments.remove(id);
   }

}
