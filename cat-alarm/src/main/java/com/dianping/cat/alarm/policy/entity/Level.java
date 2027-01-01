package com.dianping.cat.alarm.policy.entity;

import static com.dianping.cat.alarm.policy.Constants.ATTR_ID;
import static com.dianping.cat.alarm.policy.Constants.ENTITY_LEVEL;

import com.dianping.cat.alarm.policy.BaseEntity;
import com.dianping.cat.alarm.policy.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Level extends BaseEntity<Level> {
   @Setter
   private String id;

   @Setter
   private String send;

   @Setter
   private Integer suspendMinute;

   @Setter
   private Integer recoverMinute;

   public Level() {
   }

   public Level(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitLevel(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Level) {
         Level _o = (Level) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public String getId() {
      return id;
   }

   public Integer getRecoverMinute() {
      return recoverMinute;
   }

   public String getSend() {
      return send;
   }

   public Integer getSuspendMinute() {
      return suspendMinute;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Level other) {
      assertAttributeEquals(other, ENTITY_LEVEL, ATTR_ID, id, other.getId());

      if (other.getSend() != null) {
         send = other.getSend();
      }

      if (other.getSuspendMinute() != null) {
         suspendMinute = other.getSuspendMinute();
      }

      if (other.getRecoverMinute() != null) {
         recoverMinute = other.getRecoverMinute();
      }
   }

}
