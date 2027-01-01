package com.dianping.cat.consumer.problem.model.entity;

import static com.dianping.cat.consumer.problem.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_SEGMENT;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.consumer.problem.model.BaseEntity;
import com.dianping.cat.consumer.problem.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Setter
   private Integer id;

   @Setter
   private int count;

   private List<String> messages = new ArrayList<String>();

   public Segment() {
   }

   public Segment(Integer id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSegment(this);
   }

   public Segment addMessage(String message) {
      messages.add(message);
      return this;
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

   public int getCount() {
      return count;
   }

   public Integer getId() {
      return id;
   }

   public List<String> getMessages() {
      return messages;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Segment incCount() {
      count++;
      return this;
   }

   public Segment incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Segment other) {
      assertAttributeEquals(other, ENTITY_SEGMENT, ATTR_ID, id, other.getId());

      count = other.getCount();
   }

}
