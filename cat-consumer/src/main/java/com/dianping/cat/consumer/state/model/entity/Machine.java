package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_IP;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_MACHINE;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class Machine extends BaseEntity<Machine> {
   @Setter
   private String m_ip;

   private Map<String, ProcessDomain> m_processDomains = new LinkedHashMap<String, ProcessDomain>();

   private Map<Long, Message> m_messages = new LinkedHashMap<Long, Message>();

   @Setter
   private long m_total;

   @Setter
   private long m_totalLoss;

   @Setter
   private double m_maxTps;

   @Setter
   private double m_avgTps;

   @Setter
   private long m_blockTotal;

   @Setter
   private long m_blockLoss;

   @Setter
   private long m_blockTime;

   @Setter
   private long m_pigeonTimeError;

   @Setter
   private long m_networkTimeError;

   @Setter
   private long m_dump;

   @Setter
   private long m_dumpLoss;

   @Setter
   private double m_size;

   @Setter
   private double m_delaySum;

   @Setter
   private double m_delayAvg;

   @Setter
   private int m_delayCount;

   public Machine() {
   }

   public Machine(String ip) {
      m_ip = ip;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachine(this);
   }

   public Machine addMessage(Message message) {
      m_messages.put(message.getId(), message);
      return this;
   }

   public Machine addProcessDomain(ProcessDomain processDomain) {
      m_processDomains.put(processDomain.getName(), processDomain);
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
      return m_messages.get(id);
   }

   public ProcessDomain findProcessDomain(String name) {
      return m_processDomains.get(name);
   }

   public Message findOrCreateMessage(Long id) {
      Message message = m_messages.get(id);

      if (message == null) {
         synchronized (m_messages) {
            message = m_messages.get(id);

            if (message == null) {
               message = new Message(id);
               m_messages.put(id, message);
            }
         }
      }

      return message;
   }

   public ProcessDomain findOrCreateProcessDomain(String name) {
      ProcessDomain processDomain = m_processDomains.get(name);

      if (processDomain == null) {
         synchronized (m_processDomains) {
            processDomain = m_processDomains.get(name);

            if (processDomain == null) {
               processDomain = new ProcessDomain(name);
               m_processDomains.put(name, processDomain);
            }
         }
      }

      return processDomain;
   }

   public double getAvgTps() {
      return m_avgTps;
   }

   public long getBlockLoss() {
      return m_blockLoss;
   }

   public long getBlockTime() {
      return m_blockTime;
   }

   public long getBlockTotal() {
      return m_blockTotal;
   }

   public double getDelayAvg() {
      return m_delayAvg;
   }

   public int getDelayCount() {
      return m_delayCount;
   }

   public double getDelaySum() {
      return m_delaySum;
   }

   public long getDump() {
      return m_dump;
   }

   public long getDumpLoss() {
      return m_dumpLoss;
   }

   public String getIp() {
      return m_ip;
   }

   public double getMaxTps() {
      return m_maxTps;
   }

   public Map<Long, Message> getMessages() {
      return m_messages;
   }

   public long getNetworkTimeError() {
      return m_networkTimeError;
   }

   public long getPigeonTimeError() {
      return m_pigeonTimeError;
   }

   public Map<String, ProcessDomain> getProcessDomains() {
      return m_processDomains;
   }

   public double getSize() {
      return m_size;
   }

   public long getTotal() {
      return m_total;
   }

   public long getTotalLoss() {
      return m_totalLoss;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_ip == null ? 0 : m_ip.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Machine other) {
      assertAttributeEquals(other, ENTITY_MACHINE, ATTR_IP, m_ip, other.getIp());

      m_total = other.getTotal();

      m_totalLoss = other.getTotalLoss();

      m_maxTps = other.getMaxTps();

      m_avgTps = other.getAvgTps();

      m_blockTotal = other.getBlockTotal();

      m_blockLoss = other.getBlockLoss();

      m_blockTime = other.getBlockTime();

      m_pigeonTimeError = other.getPigeonTimeError();

      m_networkTimeError = other.getNetworkTimeError();

      m_dump = other.getDump();

      m_dumpLoss = other.getDumpLoss();

      m_size = other.getSize();

      m_delaySum = other.getDelaySum();

      m_delayAvg = other.getDelayAvg();

      m_delayCount = other.getDelayCount();
   }

   public Message removeMessage(Long id) {
      return m_messages.remove(id);
   }

   public ProcessDomain removeProcessDomain(String name) {
      return m_processDomains.remove(name);
   }

}
