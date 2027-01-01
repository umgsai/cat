package com.dianping.cat.consumer.all.config.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.all.config.BaseEntity;
import com.dianping.cat.consumer.all.config.IVisitor;

public class AllConfig extends BaseEntity<AllConfig> {
   private Map<String, Report> reports = new LinkedHashMap<String, Report>();

   public AllConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitAllConfig(this);
   }

   public AllConfig addReport(Report report) {
      reports.put(report.getId(), report);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof AllConfig) {
         AllConfig _o = (AllConfig) obj;

         if (!equals(getReports(), _o.getReports())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Report findReport(String id) {
      return reports.get(id);
   }

   public Report findOrCreateReport(String id) {
      Report report = reports.get(id);

      if (report == null) {
         synchronized (reports) {
            report = reports.get(id);

            if (report == null) {
               report = new Report(id);
               reports.put(id, report);
            }
         }
      }

      return report;
   }

   public Map<String, Report> getReports() {
      return reports;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (reports == null ? 0 : reports.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(AllConfig other) {
   }

   public Report removeReport(String id) {
      return reports.remove(id);
   }

}
