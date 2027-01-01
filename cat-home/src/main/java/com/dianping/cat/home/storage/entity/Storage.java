package com.dianping.cat.home.storage.entity;

import static com.dianping.cat.home.storage.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.Constants.ENTITY_STORAGE;

import com.dianping.cat.home.storage.BaseEntity;
import com.dianping.cat.home.storage.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Storage extends BaseEntity<Storage> {
   @Setter
   private String id;

   @Setter
   private String department;

   @Setter
   private String productline;

   @Setter
   private String title;

   public Storage() {
   }

   public Storage(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitStorage(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Storage) {
         Storage _o = (Storage) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getDepartment() {
      return department;
   }

   public String getId() {
      return id;
   }

   public String getProductline() {
      return productline;
   }

   public String getTitle() {
      return title;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Storage other) {
      assertAttributeEquals(other, ENTITY_STORAGE, ATTR_ID, id, other.getId());

      if (other.getDepartment() != null) {
         department = other.getDepartment();
      }

      if (other.getProductline() != null) {
         productline = other.getProductline();
      }

      if (other.getTitle() != null) {
         title = other.getTitle();
      }
   }

}
