package com.dianping.cat.home.server.entity;

import static com.dianping.cat.home.server.Constants.ATTR_ID;
import static com.dianping.cat.home.server.Constants.ENTITY_ITEM;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.server.BaseEntity;
import com.dianping.cat.home.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Item extends BaseEntity<Item> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Segment> segments = new LinkedHashMap<String, Segment>();

   public Item() {
   }

   public Item(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitItem(this);
   }

   public Item addSegment(Segment segment) {
      segments.put(segment.getId(), segment);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Item) {
         Item _o = (Item) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Segment findSegment(String id) {
      return segments.get(id);
   }

   public Segment findOrCreateSegment(String id) {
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

   public Map<String, Segment> getSegments() {
      return segments;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Item other) {
      assertAttributeEquals(other, ENTITY_ITEM, ATTR_ID, id, other.getId());

   }

   public Segment removeSegment(String id) {
      return segments.remove(id);
   }

}
