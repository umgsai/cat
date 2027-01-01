package com.dianping.cat.consumer.business.model.entity;

import static com.dianping.cat.consumer.business.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.business.model.Constants.ENTITY_BUSINESS_ITEM;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.business.model.BaseEntity;
import com.dianping.cat.consumer.business.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class BusinessItem extends BaseEntity<BusinessItem> {
   @Setter
   private String id;

   @Setter
   private String type;

   private Map<Integer, Segment> segments = new LinkedHashMap<Integer, Segment>();

   public BusinessItem() {
   }

   public BusinessItem(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitBusinessItem(this);
   }

   public BusinessItem addSegment(Segment segment) {
      segments.put(segment.getId(), segment);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof BusinessItem) {
         BusinessItem _o = (BusinessItem) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Segment findSegment(Integer id) {
      return segments.get(id);
   }

   public Segment findOrCreateSegment(Integer id) {
      Segment segment = segments.get(id);

      if (segment == null) {
         synchronized (segments) {
            segment = segments.get(id);

            if (segment == null) {
               segment = new Segment(id);
               segments.put(id, segment);
            }
         }
      }

      return segment;
   }

   public String getId() {
      return id;
   }

   public Map<Integer, Segment> getSegments() {
      return segments;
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
   public void mergeAttributes(BusinessItem other) {
      assertAttributeEquals(other, ENTITY_BUSINESS_ITEM, ATTR_ID, id, other.getId());

      if (other.getType() != null) {
         type = other.getType();
      }
   }

   public Segment removeSegment(Integer id) {
      return segments.remove(id);
   }

}
