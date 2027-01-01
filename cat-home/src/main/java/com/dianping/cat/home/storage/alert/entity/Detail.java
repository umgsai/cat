package com.dianping.cat.home.storage.alert.entity;

import static com.dianping.cat.home.storage.alert.Constants.ATTR_CONTENT;
import static com.dianping.cat.home.storage.alert.Constants.ENTITY_DETAIL;

import com.dianping.cat.home.storage.alert.BaseEntity;
import com.dianping.cat.home.storage.alert.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Detail extends BaseEntity<Detail> {
   @Setter
   private String content;

   @Setter
   private int level;

   public Detail() {
   }

   public Detail(String content) {
      this.content = content;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDetail(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Detail) {
         Detail _o = (Detail) obj;

         if (!equals(getContent(), _o.getContent())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getContent() {
      return content;
   }

   public int getLevel() {
      return level;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (content == null ? 0 : content.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Detail other) {
      assertAttributeEquals(other, ENTITY_DETAIL, ATTR_CONTENT, content, other.getContent());

      level = other.getLevel();
   }

}
