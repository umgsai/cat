package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_ID;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_TARGET;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Target extends BaseEntity<Target> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String title;

   @Getter
   @Setter
   private int level;

   @Getter
   @Setter
   private int count;

   @Getter
   private List<Detail> details = new ArrayList<Detail>();

   public Target() {
   }

   public Target(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitTarget(this);
   }

   public Target addDetail(Detail detail) {
      details.add(detail);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Target) {
         Target _o = (Target) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Detail findDetail(String content) {
      for (Detail detail : details) {
         if (!equals(detail.getContent(), content)) {
            continue;
         }

         return detail;
      }

      return null;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Target incCount() {
      count++;
      return this;
   }

   public Target incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Target other) {
      assertAttributeEquals(other, ENTITY_TARGET, ATTR_ID, id, other.getId());

      if (other.getTitle() != null) {
         title = other.getTitle();
      }

      level = other.getLevel();

      count = other.getCount();
   }

   public Detail removeDetail(String content) {
      int len = details.size();

      for (int i = 0; i < len; i++) {
         Detail detail = details.get(i);

         if (!equals(detail.getContent(), content)) {
            continue;
         }

         return details.remove(i);
      }

      return null;
   }

}
