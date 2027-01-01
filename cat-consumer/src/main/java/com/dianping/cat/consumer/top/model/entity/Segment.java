package com.dianping.cat.consumer.top.model.entity;

import static com.dianping.cat.consumer.top.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.top.model.Constants.ENTITY_SEGMENT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.top.model.BaseEntity;
import com.dianping.cat.consumer.top.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Getter
   @Setter
   private Integer id;

   @Getter
   @Setter
   private long error;

   @Getter
   @Setter
   private long url;

   @Getter
   @Setter
   private double urlDuration;

   @Getter
   @Setter
   private long service;

   @Getter
   @Setter
   private double serviceDuration;

   @Getter
   @Setter
   private long sql;

   @Getter
   @Setter
   private double sqlDuration;

   @Getter
   @Setter
   private long call;

   @Getter
   @Setter
   private double callDuration;

   @Getter
   @Setter
   private long cache;

   @Getter
   @Setter
   private double cacheDuration;

   @Getter
   @Setter
   private long urlError;

   @Getter
   @Setter
   private double urlSum;

   @Getter
   @Setter
   private long serviceError;

   @Getter
   @Setter
   private double serviceSum;

   @Getter
   @Setter
   private long sqlError;

   @Getter
   @Setter
   private double sqlSum;

   @Getter
   @Setter
   private long callError;

   @Getter
   @Setter
   private double callSum;

   @Getter
   @Setter
   private long cacheError;

   @Getter
   @Setter
   private double cacheSum;

   @Getter
   private Map<String, Error> errors = new LinkedHashMap<String, Error>();

   @Getter
   private Map<String, Machine> machines = new LinkedHashMap<String, Machine>();

   public Segment() {
   }

   public Segment(Integer id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSegment(this);
   }

   public Segment addError(Error error) {
      errors.put(error.getId(), error);
      return this;
   }

   public Segment addMachine(Machine machine) {
      machines.put(machine.getId(), machine);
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

   public Error findError(String id) {
      return errors.get(id);
   }

   public Machine findMachine(String id) {
      return machines.get(id);
   }

   public Error findOrCreateError(String id) {
      Error error = errors.get(id);

      if (error == null) {
         synchronized (errors) {
            error = errors.get(id);

            if (error == null) {
               error = new Error(id);
               errors.put(id, error);
            }
         }
      }

      return error;
   }

   public Machine findOrCreateMachine(String id) {
      Machine machine = machines.get(id);

      if (machine == null) {
         synchronized (machines) {
            machine = machines.get(id);

            if (machine == null) {
               machine = new Machine(id);
               machines.put(id, machine);
            }
         }
      }

      return machine;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Segment incError() {
      error++;
      return this;
   }

   public Segment incError(long error) {
      this.error += error;
      return this;
   }

   @Override
   public void mergeAttributes(Segment other) {
      assertAttributeEquals(other, ENTITY_SEGMENT, ATTR_ID, id, other.getId());

      error = other.getError();

      url = other.getUrl();

      urlDuration = other.getUrlDuration();

      service = other.getService();

      serviceDuration = other.getServiceDuration();

      sql = other.getSql();

      sqlDuration = other.getSqlDuration();

      call = other.getCall();

      callDuration = other.getCallDuration();

      cache = other.getCache();

      cacheDuration = other.getCacheDuration();

      urlError = other.getUrlError();

      urlSum = other.getUrlSum();

      serviceError = other.getServiceError();

      serviceSum = other.getServiceSum();

      sqlError = other.getSqlError();

      sqlSum = other.getSqlSum();

      callError = other.getCallError();

      callSum = other.getCallSum();

      cacheError = other.getCacheError();

      cacheSum = other.getCacheSum();
   }

   public Error removeError(String id) {
      return errors.remove(id);
   }

   public Machine removeMachine(String id) {
      return machines.remove(id);
   }

}
