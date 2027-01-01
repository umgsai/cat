package com.dianping.cat.configuration.reload.entity;

import com.dianping.cat.configuration.reload.BaseEntity;
import com.dianping.cat.configuration.reload.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class ReportPeriod extends BaseEntity<ReportPeriod> {
   @Setter
   @Accessors(chain = true)
   private String id;

   public ReportPeriod() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitReportPeriod(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ReportPeriod) {
         ReportPeriod _o = (ReportPeriod) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ReportPeriod other) {
      if (other.getId() != null) {
         id = other.getId();
      }
   }

}
