package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_MESSAGE;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Message extends BaseEntity<Message> {
   @Getter
   @Setter
   private Long id;

   @Getter
   @Setter
   private java.util.Date time;

   @Getter
   @Setter
   private long total;

   @Getter
   @Setter
   private long totalLoss;

   @Getter
   @Setter
   private long dump;

   @Getter
   @Setter
   private long dumpLoss;

   @Getter
   @Setter
   private double size;

   @Getter
   @Setter
   private double delaySum;

   @Getter
   @Setter
   private int delayCount;

   @Getter
   @Setter
   private long pigeonTimeError;

   @Getter
   @Setter
   private long networkTimeError;

   @Getter
   @Setter
   private long blockTotal;

   @Getter
   @Setter
   private long blockLoss;

   @Getter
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
