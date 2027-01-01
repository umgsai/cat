package com.dianping.cat.configuration.web.url.entity;

import static com.dianping.cat.configuration.web.url.Constants.ATTR_NAME;
import static com.dianping.cat.configuration.web.url.Constants.ENTITY_PATTERN_ITEM;

import com.dianping.cat.configuration.web.url.BaseEntity;
import com.dianping.cat.configuration.web.url.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class PatternItem extends BaseEntity<PatternItem> {
   @Getter
   @Setter
   private String group;

   @Getter
   @Setter
   private String name;

   @Getter
   @Setter
   private String pattern;

   @Getter
   @Setter
   private String domain;

   @Getter
   @Setter
   private int id;

   public PatternItem() {
   }

   public PatternItem(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitPatternItem(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof PatternItem) {
         PatternItem _o = (PatternItem) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(PatternItem other) {
      assertAttributeEquals(other, ENTITY_PATTERN_ITEM, ATTR_NAME, name, other.getName());

      if (other.getGroup() != null) {
         group = other.getGroup();
      }

      if (other.getPattern() != null) {
         pattern = other.getPattern();
      }

      if (other.getDomain() != null) {
         domain = other.getDomain();
      }

      id = other.getId();
   }

}
