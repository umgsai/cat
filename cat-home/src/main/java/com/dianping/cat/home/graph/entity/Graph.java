package com.dianping.cat.home.graph.entity;

import static com.dianping.cat.home.graph.Constants.ATTR_ID;
import static com.dianping.cat.home.graph.Constants.ENTITY_GRAPH;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.graph.BaseEntity;
import com.dianping.cat.home.graph.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Graph extends BaseEntity<Graph> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Item> items = new LinkedHashMap<String, Item>();

   public Graph() {
   }

   public Graph(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGraph(this);
   }

   public Graph addItem(Item item) {
      items.put(item.getId(), item);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Graph) {
         Graph _o = (Graph) obj;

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
   public void mergeAttributes(Graph other) {
      assertAttributeEquals(other, ENTITY_GRAPH, ATTR_ID, id, other.getId());

   }

   public Item removeItem(String id) {
      return items.remove(id);
   }

}
