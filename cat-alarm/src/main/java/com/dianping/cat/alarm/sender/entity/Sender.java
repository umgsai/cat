package com.dianping.cat.alarm.sender.entity;

import static com.dianping.cat.alarm.sender.Constants.ATTR_ID;
import static com.dianping.cat.alarm.sender.Constants.ENTITY_SENDER;

import java.util.ArrayList;
import java.util.List;

import com.dianping.cat.alarm.sender.BaseEntity;
import com.dianping.cat.alarm.sender.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Sender extends BaseEntity<Sender> {
   @Setter
   private String id;

   @Setter
   private String url;

   @Setter
   private String type;

   @Setter
   private String successCode;

   @Setter
   private boolean batchSend;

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

   public boolean getBatchSend() {
      return batchSend;
   }

   public String getId() {
      return id;
   }

   public List<Par> getPars() {
      return pars;
   }

   public String getSuccessCode() {
      return successCode;
   }

   public String getType() {
      return type;
   }

   public String getUrl() {
      return url;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public boolean isBatchSend() {
      return batchSend;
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
