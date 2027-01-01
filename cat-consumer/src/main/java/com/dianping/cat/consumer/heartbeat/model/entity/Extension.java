package com.dianping.cat.consumer.heartbeat.model.entity;

import static com.dianping.cat.consumer.heartbeat.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.heartbeat.model.Constants.ENTITY_EXTENSION;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.heartbeat.model.BaseEntity;
import com.dianping.cat.consumer.heartbeat.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Extension extends BaseEntity<Extension> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Detail> details = new LinkedHashMap<String, Detail>();

   public Extension() {
   }

   public Extension(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExtension(this);
   }

   public Extension addDetail(Detail detail) {
      details.put(detail.getId(), detail);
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

   public Detail findDetail(String id) {
      return details.get(id);
   }

   public Detail findOrCreateDetail(String id) {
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

   public Map<String, Detail> getDetails() {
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

   }

   public Detail removeDetail(String id) {
      return details.remove(id);
   }

}
