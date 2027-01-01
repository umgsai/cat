package com.dianping.cat.consumer.top.model.entity;

import static com.dianping.cat.consumer.top.model.Constants.ATTR_NAME;
import static com.dianping.cat.consumer.top.model.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.top.model.BaseEntity;
import com.dianping.cat.consumer.top.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Domain extends BaseEntity<Domain> {
   @Setter
   @Accessors(chain = true)
   private String name;

   private Map<Integer, Segment> segments = new LinkedHashMap<Integer, Segment>();

   public Domain() {
   }

   public Domain(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addSegment(Segment segment) {
      segments.put(segment.getId(), segment);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getName(), _o.getName())) {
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

   public String getName() {
      return name;
   }

   public Map<Integer, Segment> getSegments() {
      return segments;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_NAME, name, other.getName());

   }

   public Segment removeSegment(Integer id) {
      return segments.remove(id);
   }

}
