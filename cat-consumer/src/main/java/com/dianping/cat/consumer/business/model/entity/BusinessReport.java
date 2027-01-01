package com.dianping.cat.consumer.business.model.entity;

import static com.dianping.cat.consumer.business.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.business.model.Constants.ENTITY_BUSINESS_REPORT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.business.model.BaseEntity;
import com.dianping.cat.consumer.business.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class BusinessReport extends BaseEntity<BusinessReport> {
   @Getter
   @Setter
   private String domain;

   @Getter
   @Setter
   private java.util.Date startTime;

   @Getter
   @Setter
   private java.util.Date endTime;

   @Getter
   private Map<String, BusinessItem> businessItems = new LinkedHashMap<String, BusinessItem>();

   public BusinessReport() {
   }

   public BusinessReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitBusinessReport(this);
   }

   public BusinessReport addBusinessItem(BusinessItem businessItem) {
      businessItems.put(businessItem.getId(), businessItem);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof BusinessReport) {
         BusinessReport _o = (BusinessReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public BusinessItem findBusinessItem(String id) {
      return businessItems.get(id);
   }

   public BusinessItem findOrCreateBusinessItem(String id) {
      BusinessItem businessItem = businessItems.get(id);

      if (businessItem == null) {
         synchronized (businessItems) {
            businessItem = businessItems.get(id);

            if (businessItem == null) {
               businessItem = new BusinessItem(id);
               businessItems.put(id, businessItem);
            }
         }
      }

      return businessItem;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(BusinessReport other) {
      assertAttributeEquals(other, ENTITY_BUSINESS_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public BusinessItem removeBusinessItem(String id) {
      return businessItems.remove(id);
   }

}
