package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_IP;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_MACHINE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Machine extends BaseEntity<Machine> {
   @Getter
   @Setter
   private String ip;

   @Getter
   private Map<String, ProcessDomain> processDomains = new LinkedHashMap<String, ProcessDomain>();

   @Getter
   private Map<Long, Message> messages = new LinkedHashMap<Long, Message>();

   @Getter
   @Setter
   private long total;

   @Getter
   @Setter
   private long totalLoss;

   @Getter
   @Setter
   private double maxTps;

   @Getter
   @Setter
   private double avgTps;

   @Getter
   @Setter
   private long blockTotal;

   @Getter
   @Setter
   private long blockLoss;

   @Getter
   @Setter
   private long blockTime;

   @Getter
   @Setter
   private long pigeonTimeError;

   @Getter
   @Setter
   private long networkTimeError;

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
   private double delayAvg;

   @Getter
   @Setter
   private int delayCount;

   public Machine() {
   }

   public Machine(String ip) {
      this.ip = ip;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachine(this);
   }

   public Machine addMessage(Message message) {
      messages.put(message.getId(), message);
      return this;
   }

   public Machine addProcessDomain(ProcessDomain processDomain) {
      processDomains.put(processDomain.getName(), processDomain);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Machine) {
         Machine _o = (Machine) obj;

         if (!equals(getIp(), _o.getIp())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Message findMessage(Long id) {
      return messages.get(id);
   }

   public ProcessDomain findProcessDomain(String name) {
      return processDomains.get(name);
   }

   public Message findOrCreateMessage(Long id) {
      Message message = messages.get(id);

      if (message == null) {
         synchronized (messages) {
            message = messages.get(id);

            if (message == null) {
               message = new Message(id);
               messages.put(id, message);
            }
         }
      }

      return message;
   }

   public ProcessDomain findOrCreateProcessDomain(String name) {
      ProcessDomain processDomain = processDomains.get(name);

      if (processDomain == null) {
         synchronized (processDomains) {
            processDomain = processDomains.get(name);

            if (processDomain == null) {
               processDomain = new ProcessDomain(name);
               processDomains.put(name, processDomain);
            }
         }
      }

      return processDomain;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (ip == null ? 0 : ip.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Machine other) {
      assertAttributeEquals(other, ENTITY_MACHINE, ATTR_IP, ip, other.getIp());

      total = other.getTotal();

      totalLoss = other.getTotalLoss();

      maxTps = other.getMaxTps();

      avgTps = other.getAvgTps();

      blockTotal = other.getBlockTotal();

      blockLoss = other.getBlockLoss();

      blockTime = other.getBlockTime();

      pigeonTimeError = other.getPigeonTimeError();

      networkTimeError = other.getNetworkTimeError();

      dump = other.getDump();

      dumpLoss = other.getDumpLoss();

      size = other.getSize();

      delaySum = other.getDelaySum();

      delayAvg = other.getDelayAvg();

      delayCount = other.getDelayCount();
   }

   public Message removeMessage(Long id) {
      return messages.remove(id);
   }

   public ProcessDomain removeProcessDomain(String name) {
      return processDomains.remove(name);
   }

}
