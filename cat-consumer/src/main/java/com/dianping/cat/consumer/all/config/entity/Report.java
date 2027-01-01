package com.dianping.cat.consumer.all.config.entity;

import static com.dianping.cat.consumer.all.config.Constants.ATTR_ID;
import static com.dianping.cat.consumer.all.config.Constants.ENTITY_REPORT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.all.config.BaseEntity;
import com.dianping.cat.consumer.all.config.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Report extends BaseEntity<Report> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Type> types = new LinkedHashMap<String, Type>();

   public Report() {
   }

   public Report(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitReport(this);
   }

   public Report addType(Type type) {
      types.put(type.getId(), type);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Report) {
         Report _o = (Report) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Type findType(String id) {
      return types.get(id);
   }

   public Type findOrCreateType(String id) {
      Type type = types.get(id);

      if (type == null) {
         synchronized (types) {
            type = types.get(id);

            if (type == null) {
               type = new Type(id);
               types.put(id, type);
            }
         }
      }

      return type;
   }

   public String getId() {
      return id;
   }

   public Map<String, Type> getTypes() {
      return types;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Report other) {
      assertAttributeEquals(other, ENTITY_REPORT, ATTR_ID, id, other.getId());

   }

   public Type removeType(String id) {
      return types.remove(id);
   }

}
