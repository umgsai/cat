package com.dianping.cat.configuration.model.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.model.BaseEntity;
import com.dianping.cat.configuration.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Domain extends BaseEntity<Domain> {
   @Setter
   private String name;

   @Setter
   private Integer id;

   @Setter
   private String tenantToken;

   @Setter
   private boolean enabled = true;

   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public Domain() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getTenantToken(), _o.getTenantToken())) {
            return false;
         }

         if (getEnabled() != _o.getEnabled()) {
            return false;
         }

         if (!dynamicAttributes.equals(_o.getDynamicAttributes())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getDynamicAttribute(String name) {
      return dynamicAttributes.get(name);
   }

   public Map<String, String> getDynamicAttributes() {
      return dynamicAttributes;
   }

   public boolean getEnabled() {
      return enabled;
   }

   public Integer getId() {
      return id;
   }

   public String getName() {
      return name;
   }

   public String getTenantToken() {
      return tenantToken;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());
      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (tenantToken == null ? 0 : tenantToken.hashCode());
      hash = hash * 31 + (enabled ? 1 : 0);
      hash = hash * 31 + dynamicAttributes.hashCode();

      return hash;
   }

   public boolean isEnabled() {
      return enabled;
   }

   @Override
   public void mergeAttributes(Domain other) {
      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

      if (other.getName() != null) {
         name = other.getName();
      }

      if (other.getId() != null) {
         id = other.getId();
      }

      if (other.getTenantToken() != null) {
         tenantToken = other.getTenantToken();
      }

      enabled = other.getEnabled();
   }

   public Domain setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
      return this;
   }

}
