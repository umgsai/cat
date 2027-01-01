package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_IP;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_MACHINE;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Machine extends BaseEntity<Machine> {
   @Getter
   @Setter
   private String ip;

   @Getter
   private List<Period> periods = new ArrayList<Period>();

   @Getter
   @Setter
   private String classpath;

   @Getter
   @Setter
   private String javaVersion;

   @Getter
   @Setter
   private String userDir;

   @Getter
   @Setter
   private String userName;

   public Machine() {
   }

   public Machine(String ip) {
      this.ip = ip;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachine(this);
   }

   public Machine addPeriod(Period period) {
      periods.add(period);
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

   public Period findPeriod(int minute) {
      for (Period period : periods) {
         if (period.getMinute() != minute) {
            continue;
         }

         return period;
      }

      return null;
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

      if (other.getClasspath() != null) {
         classpath = other.getClasspath();
      }

      if (other.getJavaVersion() != null) {
         javaVersion = other.getJavaVersion();
      }

      if (other.getUserDir() != null) {
         userDir = other.getUserDir();
      }

      if (other.getUserName() != null) {
         userName = other.getUserName();
      }
   }

   public Period removePeriod(int minute) {
      int len = periods.size();

      for (int i = 0; i < len; i++) {
         Period period = periods.get(i);

         if (period.getMinute() != minute) {
            continue;
         }

         return periods.remove(i);
      }

      return null;
   }

}
