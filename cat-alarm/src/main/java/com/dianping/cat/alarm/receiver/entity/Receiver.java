package com.dianping.cat.alarm.receiver.entity;

import static com.dianping.cat.alarm.receiver.Constants.ATTR_ID;
import static com.dianping.cat.alarm.receiver.Constants.ENTITY_RECEIVER;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.receiver.BaseEntity;
import com.dianping.cat.alarm.receiver.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Receiver extends BaseEntity<Receiver> {
   @Setter
   private String id;

   @Setter
   private Boolean enable;

   private List<String> emails = new ArrayList<String>();

   private List<String> dxs = new ArrayList<String>();

   private List<String> phones = new ArrayList<String>();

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

   public List<String> getDxs() {
      return dxs;
   }

   public List<String> getEmails() {
      return emails;
   }

   public Boolean getEnable() {
      return enable;
   }

   public String getId() {
      return id;
   }

   public List<String> getPhones() {
      return phones;
   }

   public List<String> getWeixins() {
      return weixins;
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
