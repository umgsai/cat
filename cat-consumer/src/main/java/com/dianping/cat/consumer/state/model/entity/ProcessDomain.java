package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_NAME;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_PROCESSDOMAIN;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ProcessDomain extends BaseEntity<ProcessDomain> {
   @Setter
   private String name;

   private Set<String> ips = new LinkedHashSet<String>();

   @Setter
   private long total;

   @Setter
   private long totalLoss;

   @Setter
   private double size;

   @Setter
   private double avg;

   private Map<Long, Detail> details = new LinkedHashMap<Long, Detail>();

   public ProcessDomain() {
   }

   public ProcessDomain(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitProcessDomain(this);
   }

   public ProcessDomain addDetail(Detail detail) {
      details.put(detail.getId(), detail);
      return this;
   }

   public ProcessDomain addIp(String ip) {
      ips.add(ip);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ProcessDomain) {
         ProcessDomain _o = (ProcessDomain) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Detail findDetail(Long id) {
      return details.get(id);
   }

   public Detail findOrCreateDetail(Long id) {
      Detail detail = details.get(id);

      if (detail == null) {
         synchronized (details) {
            detail = details.get(id);

            if (detail == null) {
               detail = new Detail(id);
               details.put(id, detail);
            }
         }
      }

      return detail;
   }

   public double getAvg() {
      return avg;
   }

   public Map<Long, Detail> getDetails() {
      return details;
   }

   public Set<String> getIps() {
      return ips;
   }

   public String getName() {
      return name;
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

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ProcessDomain other) {
      assertAttributeEquals(other, ENTITY_PROCESSDOMAIN, ATTR_NAME, name, other.getName());

      total = other.getTotal();

      totalLoss = other.getTotalLoss();

      size = other.getSize();

      avg = other.getAvg();
   }

   public Detail removeDetail(Long id) {
      return details.remove(id);
   }

}
