package com.dianping.cat.status.model.entity;

import static com.dianping.cat.status.model.Constants.ATTR_ID;
import static com.dianping.cat.status.model.Constants.ENTITY_EXTENSION;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Extension extends BaseEntity<Extension> {
   @Setter
   private String id;

   @Setter
   private String description;

   private Map<String, ExtensionDetail> details = new LinkedHashMap<String, ExtensionDetail>();

   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public Extension() {
   }

   public Extension(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExtension(this);
   }

   public Extension addExtensionDetail(ExtensionDetail extensionDetail) {
      details.put(extensionDetail.getId(), extensionDetail);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Extension) {
         Extension _o = (Extension) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public ExtensionDetail findExtensionDetail(String id) {
      return details.get(id);
   }

   public ExtensionDetail findOrCreateExtensionDetail(String id) {
      ExtensionDetail extensionDetail = details.get(id);

      if (extensionDetail == null) {
         synchronized (details) {
            extensionDetail = details.get(id);

            if (extensionDetail == null) {
               extensionDetail = new ExtensionDetail(id);
               details.put(id, extensionDetail);
            }
         }
      }

      return extensionDetail;
   }

   public String getDynamicAttribute(String name) {
      return dynamicAttributes.get(name);
   }

   public Map<String, String> getDynamicAttributes() {
      return dynamicAttributes;
   }

   public String getDescription() {
      return description;
   }

   public Map<String, ExtensionDetail> getDetails() {
      return details;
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
   public void mergeAttributes(Extension other) {
      assertAttributeEquals(other, ENTITY_EXTENSION, ATTR_ID, id, other.getId());

      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

   }

   public ExtensionDetail removeExtensionDetail(String id) {
      return details.remove(id);
   }

   public Extension setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
      return this;
   }

}
