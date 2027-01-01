package com.dianping.cat.home.dependency.format.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.home.dependency.format.BaseEntity;
import com.dianping.cat.home.dependency.format.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class ProductLine extends BaseEntity<ProductLine> {
   @Setter
   private String id;

   @Setter
   private Integer colInside;

   private List<Domain> domains = new ArrayList<Domain>();

   public ProductLine() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitProductLine(this);
   }

   public ProductLine addDomain(Domain domain) {
      domains.add(domain);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ProductLine) {
         ProductLine _o = (ProductLine) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         if (!equals(getColInside(), _o.getColInside())) {
            return false;
         }

         if (!equals(getDomains(), _o.getDomains())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Integer getColInside() {
      return colInside;
   }

   public List<Domain> getDomains() {
      return domains;
   }

   public String getId() {
      return id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());
      hash = hash * 31 + (colInside == null ? 0 : colInside.hashCode());
      for (Domain e : domains) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(ProductLine other) {
      if (other.getId() != null) {
         id = other.getId();
      }

      if (other.getColInside() != null) {
         colInside = other.getColInside();
      }
   }

}
