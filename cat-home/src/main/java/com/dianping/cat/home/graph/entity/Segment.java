package com.dianping.cat.home.graph.entity;

import static com.dianping.cat.home.graph.Constants.ATTR_ID;
import static com.dianping.cat.home.graph.Constants.ENTITY_SEGMENT;

import com.dianping.cat.home.graph.BaseEntity;
import com.dianping.cat.home.graph.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String category;

   @Getter
   @Setter
   private String measure;

   @Getter
   @Setter
   private String endPoint;

   @Getter
   @Setter
   private String tags;

   @Getter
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

      if (other.getMeasure() != null) {
         measure = other.getMeasure();
      }

      if (other.getEndPoint() != null) {
         endPoint = other.getEndPoint();
      }

      if (other.getTags() != null) {
         tags = other.getTags();
      }

      if (other.getType() != null) {
         type = other.getType();
      }
   }

}
