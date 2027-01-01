package com.dianping.cat.home.utilization.entity;

import static com.dianping.cat.home.utilization.Constants.ATTR_ID;
import static com.dianping.cat.home.utilization.Constants.ENTITY_MACHINESTATE;

import com.dianping.cat.home.utilization.BaseEntity;
import com.dianping.cat.home.utilization.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class MachineState extends BaseEntity<MachineState> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private long count;

   @Getter
   @Setter
   private double sum;

   @Getter
   @Setter
   private double avg;

   @Getter
   @Setter
   private double avgMax;

   public MachineState() {
   }

   public MachineState(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMachineState(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof MachineState) {
         MachineState _o = (MachineState) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(MachineState other) {
      assertAttributeEquals(other, ENTITY_MACHINESTATE, ATTR_ID, id, other.getId());

      count = other.getCount();

      sum = other.getSum();

      avg = other.getAvg();

      avgMax = other.getAvgMax();
   }

}
