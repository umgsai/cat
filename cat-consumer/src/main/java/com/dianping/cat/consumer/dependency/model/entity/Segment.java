package com.dianping.cat.consumer.dependency.model.entity;

import static com.dianping.cat.consumer.dependency.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_SEGMENT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.dependency.model.BaseEntity;
import com.dianping.cat.consumer.dependency.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Setter
   private Integer id;

   @Setter
   private Integer exceptionCount;

   private Map<String, Index> indexs = new LinkedHashMap<String, Index>();

   private Map<String, Dependency> dependencies = new LinkedHashMap<String, Dependency>();

   public Segment() {
   }

   public Segment(Integer id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSegment(this);
   }

   public Segment addDependency(Dependency dependency) {
      dependencies.put(dependency.getKey(), dependency);
      return this;
   }

   public Segment addIndex(Index index) {
      indexs.put(index.getName(), index);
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

   public Dependency findDependency(String key) {
      return dependencies.get(key);
   }

   public Index findIndex(String name) {
      return indexs.get(name);
   }

   public Dependency findOrCreateDependency(String key) {
      Dependency dependency = dependencies.get(key);

      if (dependency == null) {
         synchronized (dependencies) {
            dependency = dependencies.get(key);

            if (dependency == null) {
               dependency = new Dependency(key);
               dependencies.put(key, dependency);
            }
         }
      }

      return dependency;
   }

   public Index findOrCreateIndex(String name) {
      Index index = indexs.get(name);

      if (index == null) {
         synchronized (indexs) {
            index = indexs.get(name);

            if (index == null) {
               index = new Index(name);
               indexs.put(name, index);
            }
         }
      }

      return index;
   }

   public Map<String, Dependency> getDependencies() {
      return dependencies;
   }

   public Integer getExceptionCount() {
      return exceptionCount;
   }

   public Integer getId() {
      return id;
   }

   public Map<String, Index> getIndexs() {
      return indexs;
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

      if (other.getExceptionCount() != null) {
         exceptionCount = other.getExceptionCount();
      }
   }

   public Dependency removeDependency(String key) {
      return dependencies.remove(key);
   }

   public Index removeIndex(String name) {
      return indexs.remove(name);
   }

}
