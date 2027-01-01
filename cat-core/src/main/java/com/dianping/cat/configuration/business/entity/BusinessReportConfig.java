package com.dianping.cat.configuration.business.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.business.BaseEntity;
import com.dianping.cat.configuration.business.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class BusinessReportConfig extends BaseEntity<BusinessReportConfig> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, BusinessItemConfig> businessItemConfigs = new LinkedHashMap<String, BusinessItemConfig>();

   private Map<String, CustomConfig> customConfigs = new LinkedHashMap<String, CustomConfig>();

   public BusinessReportConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitBusinessReportConfig(this);
   }

   public BusinessReportConfig addBusinessItemConfig(BusinessItemConfig businessItemConfig) {
      businessItemConfigs.put(businessItemConfig.getId(), businessItemConfig);
      return this;
   }

   public BusinessReportConfig addCustomConfig(CustomConfig customConfig) {
      customConfigs.put(customConfig.getId(), customConfig);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof BusinessReportConfig) {
         BusinessReportConfig _o = (BusinessReportConfig) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getBusinessItemConfigs(), _o.getBusinessItemConfigs())) {
            return false;
         }

         if (!equals(getCustomConfigs(), _o.getCustomConfigs())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public BusinessItemConfig findBusinessItemConfig(String id) {
      return businessItemConfigs.get(id);
   }

   public CustomConfig findCustomConfig(String id) {
      return customConfigs.get(id);
   }

   public Map<String, BusinessItemConfig> getBusinessItemConfigs() {
      return businessItemConfigs;
   }

   public Map<String, CustomConfig> getCustomConfigs() {
      return customConfigs;
   }

   public String getId() {
      return id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (businessItemConfigs == null ? 0 : businessItemConfigs.hashCode());
      hash = hash * 31 + (customConfigs == null ? 0 : customConfigs.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(BusinessReportConfig other) {
      if (other.getId() != null) {
         id = other.getId();
      }
   }

   public BusinessItemConfig removeBusinessItemConfig(String id) {
      return businessItemConfigs.remove(id);
   }

   public CustomConfig removeCustomConfig(String id) {
      return customConfigs.remove(id);
   }

}
