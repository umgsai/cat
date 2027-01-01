package com.dianping.cat.home.business.entity;

import static com.dianping.cat.home.business.Constants.ATTR_ID;
import static com.dianping.cat.home.business.Constants.ENTITY_TAG;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.home.business.BaseEntity;
import com.dianping.cat.home.business.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Tag extends BaseEntity<Tag> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private List<BusinessItem> businessItems = new ArrayList<BusinessItem>();

   public Tag() {
   }

   public Tag(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTag(this);
   }

   public Tag addBusinessItem(BusinessItem businessItem) {
      businessItems.add(businessItem);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Tag) {
         Tag _o = (Tag) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public List<BusinessItem> getBusinessItems() {
      return businessItems;
   }

   public String getId() {
      return id;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Tag other) {
      assertAttributeEquals(other, ENTITY_TAG, ATTR_ID, id, other.getId());

   }

}
