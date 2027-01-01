package com.dianping.cat.home.alert.summary.entity;

import static com.dianping.cat.home.alert.summary.Constants.ATTR_NAME;
import static com.dianping.cat.home.alert.summary.Constants.ENTITY_CATEGORY;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.home.alert.summary.BaseEntity;
import com.dianping.cat.home.alert.summary.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class Category extends BaseEntity<Category> {
   @Getter
   @Setter
   @Accessors(chain = true)
   private String name;

   @Getter
   private List<Alert> alerts = new ArrayList<Alert>();

   public Category() {
   }

   public Category(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitCategory(this);
   }

   public Category addAlert(Alert alert) {
      alerts.add(alert);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Category) {
         Category _o = (Category) obj;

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
   public void mergeAttributes(Category other) {
      assertAttributeEquals(other, ENTITY_CATEGORY, ATTR_NAME, name, other.getName());

   }

}
