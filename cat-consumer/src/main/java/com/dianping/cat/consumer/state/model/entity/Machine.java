package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_IP;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_MACHINE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Machine extends BaseEntity<Machine> {
   @Setter
   private String ip;

   private Map<String, ProcessDomain> processDomains = new LinkedHashMap<String, ProcessDomain>();

   private Map<Long, Message> messages = new LinkedHashMap<Long, Message>();

   @Setter
   private long total;

   @Setter
   private long totalLoss;

   @Setter
   private double maxTps;

   @Setter
   private double avgTps;

   @Setter
   private long blockTotal;

   @Setter
   private long blockLoss;

   @Setter
   private long blockTime;

   @Setter
   private long pigeonTimeError;

   @Setter
   private long networkTimeError;

   @Setter
   private long dump;

   @Setter
   private long dumpLoss;

   @Setter
   private double size;

   @Setter
   private double delaySum;

   @Setter
   private double delayAvg;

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

   public double getAvgTps() {
      return avgTps;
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

   public double getDelayAvg() {
      return delayAvg;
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

   public String getIp() {
      return ip;
   }

   public double getMaxTps() {
      return maxTps;
   }

   public Map<Long, Message> getMessages() {
      return messages;
   }

   public long getNetworkTimeError() {
      return networkTimeError;
   }

   public long getPigeonTimeError() {
      return pigeonTimeError;
   }

   public Map<String, ProcessDomain> getProcessDomains() {
      return processDomains;
   }

   public double getSize() {
      return size;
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
