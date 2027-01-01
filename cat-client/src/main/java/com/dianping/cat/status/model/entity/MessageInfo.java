package com.dianping.cat.status.model.entity;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class MessageInfo extends BaseEntity<MessageInfo> {
   @Setter
   private long produced;

   @Setter
   private long overflowed;

   @Setter
   private long bytes;

   public MessageInfo() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMessage(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof MessageInfo) {
         MessageInfo _o = (MessageInfo) obj;

         if (getProduced() != _o.getProduced()) {
            return false;
         }

         if (getOverflowed() != _o.getOverflowed()) {
            return false;
         }

         if (getBytes() != _o.getBytes()) {
            return false;
         }


         return true;
      }

      return false;
   }

   public long getBytes() {
      return bytes;
   }

   public long getOverflowed() {
      return overflowed;
   }

   public long getProduced() {
      return produced;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (int) (produced ^ (produced >>> 32));
      hash = hash * 31 + (int) (overflowed ^ (overflowed >>> 32));
      hash = hash * 31 + (int) (bytes ^ (bytes >>> 32));

      return hash;
   }

   @Override
   public void mergeAttributes(MessageInfo other) {
      produced = other.getProduced();

      overflowed = other.getOverflowed();

      bytes = other.getBytes();
   }

}
