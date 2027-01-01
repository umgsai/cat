package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_MESSAGE;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Message extends BaseEntity<Message> {
   @Setter
   private Long id;

   @Setter
   private java.util.Date time;

   @Setter
   private long total;

   @Setter
   private long totalLoss;

   @Setter
   private long dump;

   @Setter
   private long dumpLoss;

   @Setter
   private double size;

   @Setter
   private double delaySum;

   @Setter
   private int delayCount;

   @Setter
   private long pigeonTimeError;

   @Setter
   private long networkTimeError;

   @Setter
   private long blockTotal;

   @Setter
   private long blockLoss;

   @Setter
   private long blockTime;

   public Message() {
   }

   public Message(Long id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMessage(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Message) {
         Message _o = (Message) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public long getBlockLoss() {
      return blockLoss;
   }

   public long getBlockTime() {
      return blockTime;
   }

   public long getBlockTotal() {
      return blockTotal;
   }

   public int getDelayCount() {
      return delayCount;
   }

   public double getDelaySum() {
      return delaySum;
   }

   public long getDump() {
      return dump;
   }

   public long getDumpLoss() {
      return dumpLoss;
   }

   public Long getId() {
      return id;
   }

   public long getNetworkTimeError() {
      return networkTimeError;
   }

   public long getPigeonTimeError() {
      return pigeonTimeError;
   }

   public double getSize() {
      return size;
   }

   public java.util.Date getTime() {
      return time;
   }

   public long getTotal() {
      return total;
   }

   public long getTotalLoss() {
      return totalLoss;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Message other) {
      assertAttributeEquals(other, ENTITY_MESSAGE, ATTR_ID, id, other.getId());

      if (other.getTime() != null) {
         time = other.getTime();
      }

      total = other.getTotal();

      totalLoss = other.getTotalLoss();

      dump = other.getDump();

      dumpLoss = other.getDumpLoss();

      size = other.getSize();

      delaySum = other.getDelaySum();

      delayCount = other.getDelayCount();

      pigeonTimeError = other.getPigeonTimeError();

      networkTimeError = other.getNetworkTimeError();

      blockTotal = other.getBlockTotal();

      blockLoss = other.getBlockLoss();

      blockTime = other.getBlockTime();
   }

}
