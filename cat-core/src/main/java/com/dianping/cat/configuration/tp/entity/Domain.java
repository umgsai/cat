package com.dianping.cat.configuration.tp.entity;

import static com.dianping.cat.configuration.tp.Constants.ATTR_ID;
import static com.dianping.cat.configuration.tp.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashSet;
import java.util.Set;

import com.dianping.cat.configuration.tp.BaseEntity;
import com.dianping.cat.configuration.tp.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Domain extends BaseEntity<Domain> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Set<String> transactionTypes = new LinkedHashSet<String>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addTransactionType(String transactionType) {
      transactionTypes.add(transactionType);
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

   public String getId() {
      return id;
   }

   public Set<String> getTransactionTypes() {
      return transactionTypes;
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

}
