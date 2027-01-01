package com.dianping.cat.home.server.entity;

import static com.dianping.cat.home.server.Constants.ATTR_ID;
import static com.dianping.cat.home.server.Constants.ENTITY_GROUP;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.server.BaseEntity;
import com.dianping.cat.home.server.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Group extends BaseEntity<Group> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Item> items = new LinkedHashMap<String, Item>();

   public Group() {
   }

   public Group(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGroup(this);
   }

   public Group addItem(Item item) {
      items.put(item.getId(), item);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Group) {
         Group _o = (Group) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Item findItem(String id) {
      return items.get(id);
   }

   public Item findOrCreateItem(String id) {
      Item item = items.get(id);

      if (item == null) {
         synchronized (items) {
            item = items.get(id);

            if (item == null) {
               item = new Item(id);
               items.put(id, item);
            }
         }
      }

      return item;
   }

   public String getId() {
      return id;
   }

   public Map<String, Item> getItems() {
      return items;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Group other) {
      assertAttributeEquals(other, ENTITY_GROUP, ATTR_ID, id, other.getId());

   }

   public Item removeItem(String id) {
      return items.remove(id);
   }

}
