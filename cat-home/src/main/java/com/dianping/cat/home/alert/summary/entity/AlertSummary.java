package com.dianping.cat.home.alert.summary.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.alert.summary.BaseEntity;
import com.dianping.cat.home.alert.summary.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class AlertSummary extends BaseEntity<AlertSummary> {
   @Setter
   private java.util.Date alertDate;

   @Setter
   private String domain;

   private Map<String, Category> categories = new LinkedHashMap<String, Category>();

   public AlertSummary() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitAlertSummary(this);
   }

   public AlertSummary addCategory(Category category) {
      categories.put(category.getName(), category);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof AlertSummary) {
         AlertSummary _o = (AlertSummary) obj;

         if (!equals(getAlertDate(), _o.getAlertDate())) {
            return false;
         }

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         if (!equals(getCategories(), _o.getCategories())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public Category findCategory(String name) {
      return categories.get(name);
   }

   public Category findOrCreateCategory(String name) {
      Category category = categories.get(name);

      if (category == null) {
         synchronized (categories) {
            category = categories.get(name);

            if (category == null) {
               category = new Category(name);
               categories.put(name, category);
            }
         }
      }

      return category;
   }

   public java.util.Date getAlertDate() {
      return alertDate;
   }

   public Map<String, Category> getCategories() {
      return categories;
   }

   public String getDomain() {
      return domain;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (alertDate == null ? 0 : alertDate.hashCode());
      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());
      hash = hash * 31 + (categories == null ? 0 : categories.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(AlertSummary other) {
      if (other.getAlertDate() != null) {
         alertDate = other.getAlertDate();
      }

      if (other.getDomain() != null) {
         domain = other.getDomain();
      }
   }

   public Category removeCategory(String name) {
      return categories.remove(name);
   }

}
