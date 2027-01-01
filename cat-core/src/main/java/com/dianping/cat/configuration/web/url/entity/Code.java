package com.dianping.cat.configuration.web.url.entity;

import static com.dianping.cat.configuration.web.url.Constants.ATTR_ID;
import static com.dianping.cat.configuration.web.url.Constants.ENTITY_CODE;

import com.dianping.cat.configuration.web.url.BaseEntity;
import com.dianping.cat.configuration.web.url.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Code extends BaseEntity<Code> {
   @Setter
   private Integer id;

   @Setter
   private String name;

   @Setter
   private Integer status;

   public Code() {
   }

   public Code(Integer id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitCode(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Code) {
         Code _o = (Code) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Integer getId() {
      return id;
   }

   public String getName() {
      return name;
   }

   public Integer getStatus() {
      return status;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Code other) {
      assertAttributeEquals(other, ENTITY_CODE, ATTR_ID, id, other.getId());

      if (other.getName() != null) {
         name = other.getName();
      }

      if (other.getStatus() != null) {
         status = other.getStatus();
      }
   }

}
