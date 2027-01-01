package com.dianping.cat.home.heartbeat.entity;

import static com.dianping.cat.home.heartbeat.Constants.ATTR_ID;
import static com.dianping.cat.home.heartbeat.Constants.ENTITY_GROUP;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.heartbeat.BaseEntity;
import com.dianping.cat.home.heartbeat.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Group extends BaseEntity<Group> {
   @Setter
   private String id;

   @Setter
   private int order;

   private Map<String, Metric> metrics = new LinkedHashMap<String, Metric>();

   public Group() {
   }

   public Group(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitGroup(this);
   }

   public Group addMetric(Metric metric) {
      metrics.put(metric.getId(), metric);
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

   public Metric findMetric(String id) {
      return metrics.get(id);
   }

   public String getId() {
      return id;
   }

   public Map<String, Metric> getMetrics() {
      return metrics;
   }

   public int getOrder() {
      return order;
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

      order = other.getOrder();
   }

   public Metric removeMetric(String id) {
      return metrics.remove(id);
   }

}
