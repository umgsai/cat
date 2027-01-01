package com.dianping.cat.consumer.state.model.entity;

import static com.dianping.cat.consumer.state.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.state.model.Constants.ENTITY_DETAIL;

import com.dianping.cat.consumer.state.model.BaseEntity;
import com.dianping.cat.consumer.state.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Detail extends BaseEntity<Detail> {
   @Setter
   private Long id;

   @Setter
   private long total;

   @Setter
   private double size;

   @Setter
   private long totalLoss;

   public Detail() {
   }

   public Detail(Long id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDetail(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Detail) {
         Detail _o = (Detail) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Long getId() {
      return id;
   }

   public double getSize() {
      return size;
   }

   public long getTotal() {
      return total;
   }

   public long getTotalLoss() {
      return totalLoss;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Detail other) {
      assertAttributeEquals(other, ENTITY_DETAIL, ATTR_ID, id, other.getId());

      total = other.getTotal();

      size = other.getSize();

      totalLoss = other.getTotalLoss();
   }

}
