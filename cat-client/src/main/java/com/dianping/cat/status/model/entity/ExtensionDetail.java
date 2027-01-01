package com.dianping.cat.status.model.entity;

import static com.dianping.cat.status.model.Constants.ATTR_ID;
import static com.dianping.cat.status.model.Constants.ENTITY_EXTENSIONDETAIL;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.status.model.BaseEntity;
import com.dianping.cat.status.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ExtensionDetail extends BaseEntity<ExtensionDetail> {
   @Setter
   private String id;

   @Setter
   private double value;

   private Map<String, String> dynamicAttributes = new LinkedHashMap<String, String>();

   public ExtensionDetail() {
   }

   public ExtensionDetail(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExtensionDetail(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ExtensionDetail) {
         ExtensionDetail _o = (ExtensionDetail) obj;

         if (!equals(getId(), _o.getId())) {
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

   public String getId() {
      return id;
   }

   public double getValue() {
      return value;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ExtensionDetail other) {
      assertAttributeEquals(other, ENTITY_EXTENSIONDETAIL, ATTR_ID, id, other.getId());

      for (Map.Entry<String, String> e : other.getDynamicAttributes().entrySet()) {
         dynamicAttributes.put(e.getKey(), e.getValue());
      }

      value = other.getValue();
   }

   public ExtensionDetail setDynamicAttribute(String name, String value) {
      dynamicAttributes.put(name, value);
      return this;
   }

}
