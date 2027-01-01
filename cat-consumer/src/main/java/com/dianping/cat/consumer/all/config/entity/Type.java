package com.dianping.cat.consumer.all.config.entity;

import static com.dianping.cat.consumer.all.config.Constants.ATTR_ID;
import static com.dianping.cat.consumer.all.config.Constants.ENTITY_TYPE;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.consumer.all.config.BaseEntity;
import com.dianping.cat.consumer.all.config.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Type extends BaseEntity<Type> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private List<Name> nameList = new ArrayList<Name>();

   public Type() {
   }

   public Type(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitType(this);
   }

   public Type addName(Name name) {
      nameList.add(name);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Type) {
         Type _o = (Type) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   public List<Name> getNameList() {
      return nameList;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Type other) {
      assertAttributeEquals(other, ENTITY_TYPE, ATTR_ID, id, other.getId());

   }

}
