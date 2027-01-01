package com.dianping.cat.home.exception.entity;

import static com.dianping.cat.home.exception.Constants.ATTR_ID;
import static com.dianping.cat.home.exception.Constants.ENTITY_EXCEPTION_EXCLUDE;

import com.dianping.cat.home.exception.BaseEntity;
import com.dianping.cat.home.exception.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true, prefix = "m_")
public class ExceptionExclude extends BaseEntity<ExceptionExclude> {
   @Setter
   private String m_id;

   @Setter
   private String m_domain;

   @Setter
   private String m_name;

   public ExceptionExclude() {
   }

   public ExceptionExclude(String id) {
      m_id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExceptionExclude(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ExceptionExclude) {
         ExceptionExclude _o = (ExceptionExclude) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getDomain() {
      return m_domain;
   }

   public String getId() {
      return m_id;
   }

   public String getName() {
      return m_name;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (m_id == null ? 0 : m_id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ExceptionExclude other) {
      assertAttributeEquals(other, ENTITY_EXCEPTION_EXCLUDE, ATTR_ID, m_id, other.getId());

      if (other.getDomain() != null) {
         m_domain = other.getDomain();
      }

      if (other.getName() != null) {
         m_name = other.getName();
      }
   }

}
