package com.dianping.cat.alarm.sender.entity;

import static com.dianping.cat.alarm.sender.Constants.ATTR_ID;
import static com.dianping.cat.alarm.sender.Constants.ENTITY_SENDER;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.sender.BaseEntity;
import com.dianping.cat.alarm.sender.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;
import lombok.experimental.Tolerate;

@Accessors(chain = true)
public class Sender extends BaseEntity<Sender> {
   @Getter
   @Setter
   private String id;

   @Getter
   @Setter
   private String url;

   @Getter
   @Setter
   private String type;

   @Getter
   @Setter
   private String successCode;

   @Getter
   @Setter
   private boolean batchSend;

   @Getter
   private List<Par> pars = new ArrayList<Par>();

   public Sender() {
   }

   public Sender(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSender(this);
   }

   public Sender addPar(Par par) {
      pars.add(par);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Sender) {
         Sender _o = (Sender) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   @Tolerate
   public boolean getBatchSend() {
      return batchSend;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Sender other) {
      assertAttributeEquals(other, ENTITY_SENDER, ATTR_ID, id, other.getId());

      if (other.getUrl() != null) {
         url = other.getUrl();
      }

      if (other.getType() != null) {
         type = other.getType();
      }

      if (other.getSuccessCode() != null) {
         successCode = other.getSuccessCode();
      }

      batchSend = other.getBatchSend();
   }

}
