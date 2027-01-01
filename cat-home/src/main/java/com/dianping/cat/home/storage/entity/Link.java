package com.dianping.cat.home.storage.entity;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.home.storage.BaseEntity;
import com.dianping.cat.home.storage.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class Link extends BaseEntity<Link> {
   @Getter
   @Setter
   @Accessors(chain = true)
   private String url;

   @Getter
   private List<String> pars = new ArrayList<String>();

   public Link() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitLink(this);
   }

   public Link addPar(String par) {
      pars.add(par);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Link) {
         Link _o = (Link) obj;

         if (!equals(getUrl(), _o.getUrl())) {
            return false;
         }

         if (!equals(getPars(), _o.getPars())) {
            return false;
         }


         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (url == null ? 0 : url.hashCode());
      for (String e : pars) {
         hash = hash * 31 + (e == null ? 0 :e.hashCode());
      }


      return hash;
   }

   @Override
   public void mergeAttributes(Link other) {
      if (other.getUrl() != null) {
         url = other.getUrl();
      }
   }

}
