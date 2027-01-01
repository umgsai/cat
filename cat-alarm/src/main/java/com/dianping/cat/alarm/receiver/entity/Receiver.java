package com.dianping.cat.alarm.receiver.entity;

import static com.dianping.cat.alarm.receiver.Constants.ATTR_ID;
import static com.dianping.cat.alarm.receiver.Constants.ENTITY_RECEIVER;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.receiver.BaseEntity;
import com.dianping.cat.alarm.receiver.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Receiver extends BaseEntity<Receiver> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private Boolean enable;

   @Getter
   private List<String> emails = new ArrayList<String>();

   @Getter
   private List<String> dxs = new ArrayList<String>();

   @Getter
   private List<String> phones = new ArrayList<String>();

   @Getter
   private List<String> weixins = new ArrayList<String>();

   public Receiver() {
   }

   public Receiver(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitReceiver(this);
   }

   public Receiver addDx(String dx) {
      dxs.add(dx);
      return this;
   }

   public Receiver addEmail(String email) {
      emails.add(email);
      return this;
   }

   public Receiver addPhone(String phone) {
      phones.add(phone);
      return this;
   }

   public Receiver addWeixin(String weixin) {
      weixins.add(weixin);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Receiver) {
         Receiver _o = (Receiver) obj;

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

   public boolean isEnable() {
      return enable != null && enable.booleanValue();
   }

   @Override
   public void mergeAttributes(Receiver other) {
      assertAttributeEquals(other, ENTITY_RECEIVER, ATTR_ID, id, other.getId());

      if (other.getEnable() != null) {
         enable = other.getEnable();
      }
   }

}
