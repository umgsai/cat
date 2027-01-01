package com.dianping.cat.consumer.problem.model.entity;

import static com.dianping.cat.consumer.problem.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_THREAD;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class JavaThread extends BaseEntity<JavaThread> {
   @Setter
   private String groupName;

   @Setter
   private String name;

   @Setter
   private String id;

   private Map<Integer, Segment> segments = new LinkedHashMap<Integer, Segment>();

   public JavaThread() {
   }

   public JavaThread(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitThread(this);
   }

   public JavaThread addSegment(Segment segment) {
      segments.put(segment.getId(), segment);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof JavaThread) {
         JavaThread _o = (JavaThread) obj;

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

   public String getGroupName() {
      return groupName;
   }

   public String getId() {
      return id;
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

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(JavaThread other) {
      assertAttributeEquals(other, ENTITY_THREAD, ATTR_ID, id, other.getId());

      if (other.getGroupName() != null) {
         groupName = other.getGroupName();
      }

      if (other.getName() != null) {
         name = other.getName();
      }
   }

   public Segment removeSegment(Integer id) {
      return segments.remove(id);
   }

}
