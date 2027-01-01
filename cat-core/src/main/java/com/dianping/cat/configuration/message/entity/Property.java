package com.dianping.cat.configuration.message.entity;

import static com.dianping.cat.configuration.message.Constants.ATTR_NAME;
import static com.dianping.cat.configuration.message.Constants.ENTITY_PROPERTY;

import com.dianping.cat.configuration.message.BaseEntity;
import com.dianping.cat.configuration.message.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Property extends BaseEntity<Property> {
   @Setter
   private String name;

   @Setter
   private String value;

   public Property() {
   }

   public Property(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitProperty(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Property) {
         Property _o = (Property) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getName() {
      return name;
   }

   public String getValue() {
      return value;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Property other) {
      assertAttributeEquals(other, ENTITY_PROPERTY, ATTR_NAME, name, other.getName());

      if (other.getValue() != null) {
         value = other.getValue();
      }
   }

}
