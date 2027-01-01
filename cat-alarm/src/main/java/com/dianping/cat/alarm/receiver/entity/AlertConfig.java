package com.dianping.cat.alarm.receiver.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.alarm.receiver.BaseEntity;
import com.dianping.cat.alarm.receiver.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class AlertConfig extends BaseEntity<AlertConfig> {
   private Map<String, Receiver> receivers = new LinkedHashMap<String, Receiver>();

   @Setter
   @Accessors(chain = true)
   private Boolean enable;

   public AlertConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitAlertConfig(this);
   }

   public AlertConfig addReceiver(Receiver receiver) {
      receivers.put(receiver.getId(), receiver);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof AlertConfig) {
         AlertConfig _o = (AlertConfig) obj;

         if (!equals(getReceivers(), _o.getReceivers())) {
            return false;
         }

         if (!equals(getEnable(), _o.getEnable())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Receiver findReceiver(String id) {
      return receivers.get(id);
   }

   public Receiver findOrCreateReceiver(String id) {
      Receiver receiver = receivers.get(id);

      if (receiver == null) {
         synchronized (receivers) {
            receiver = receivers.get(id);

            if (receiver == null) {
               receiver = new Receiver(id);
               receivers.put(id, receiver);
            }
         }
      }

      return receiver;
   }

   public Boolean getEnable() {
      return enable;
   }

   public Map<String, Receiver> getReceivers() {
      return receivers;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (receivers == null ? 0 : receivers.hashCode());
      hash = hash * 31 + (enable == null ? 0 : enable.hashCode());

      return hash;
   }

   public boolean isEnable() {
      return enable != null && enable.booleanValue();
   }

   @Override
   public void mergeAttributes(AlertConfig other) {
      if (other.getEnable() != null) {
         enable = other.getEnable();
      }
   }

   public Receiver removeReceiver(String id) {
      return receivers.remove(id);
   }

}
