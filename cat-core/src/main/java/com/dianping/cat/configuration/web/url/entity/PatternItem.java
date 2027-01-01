package com.dianping.cat.configuration.web.url.entity;

import static com.dianping.cat.configuration.web.url.Constants.ATTR_NAME;
import static com.dianping.cat.configuration.web.url.Constants.ENTITY_PATTERN_ITEM;

import com.dianping.cat.configuration.web.url.BaseEntity;
import com.dianping.cat.configuration.web.url.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class PatternItem extends BaseEntity<PatternItem> {
   @Setter
   private String m_group;

   @Setter
   private String m_name;

   @Setter
   private String m_pattern;

   @Setter
   private String m_domain;

   @Setter
   private int m_id;

   public PatternItem() {
   }

   public PatternItem(String name) {
      m_name = name;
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

   public String getDomain() {
      return m_domain;
   }

   public String getGroup() {
      return m_group;
   }

   public int getId() {
      return m_id;
   }

   public String getName() {
      return m_name;
   }

   public String getPattern() {
      return m_pattern;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_name == null ? 0 : m_name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(PatternItem other) {
      assertAttributeEquals(other, ENTITY_PATTERN_ITEM, ATTR_NAME, m_name, other.getName());

      if (other.getGroup() != null) {
         m_group = other.getGroup();
      }

      if (other.getPattern() != null) {
         m_pattern = other.getPattern();
      }

      if (other.getDomain() != null) {
         m_domain = other.getDomain();
      }

      m_id = other.getId();
   }

}
