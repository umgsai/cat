package com.dianping.cat.home.server.entity;

import static com.dianping.cat.home.server.Constants.ATTR_ID;
import static com.dianping.cat.home.server.Constants.ENTITY_SEGMENT;

import com.dianping.cat.home.server.BaseEntity;
import com.dianping.cat.home.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Setter
   private String id;

   @Setter
   private String category;

   @Setter
   private String type;

   public Segment() {
   }

   public Segment(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSegment(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Segment) {
         Segment _o = (Segment) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getCategory() {
      return category;
   }

   public String getId() {
      return id;
   }

   public String getType() {
      return type;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Segment other) {
      assertAttributeEquals(other, ENTITY_SEGMENT, ATTR_ID, id, other.getId());

      if (other.getCategory() != null) {
         category = other.getCategory();
      }

      if (other.getType() != null) {
         type = other.getType();
      }
   }

}
