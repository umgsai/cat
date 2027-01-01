package com.dianping.cat.configuration.message.entity;

import static com.dianping.cat.configuration.message.Constants.ATTR_ID;
import static com.dianping.cat.configuration.message.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.configuration.message.BaseEntity;
import com.dianping.cat.configuration.message.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Domain extends BaseEntity<Domain> {
   @Setter
   private String id;

   @Setter
   private String startTypes;

   @Setter
   private String matchTypes;

   private Map<String, Property> properties = new LinkedHashMap<String, Property>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addProperty(Property property) {
      properties.put(property.getName(), property);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Property findProperty(String name) {
      return properties.get(name);
   }

   public String getId() {
      return id;
   }

   public String getMatchTypes() {
      return matchTypes;
   }

   public Map<String, Property> getProperties() {
      return properties;
   }

   public String getStartTypes() {
      return startTypes;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_ID, id, other.getId());

   }

   public Property removeProperty(String name) {
      return properties.remove(name);
   }

}
