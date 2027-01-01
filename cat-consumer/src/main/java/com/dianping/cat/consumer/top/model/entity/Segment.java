package com.dianping.cat.consumer.top.model.entity;

import static com.dianping.cat.consumer.top.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.top.model.Constants.ENTITY_SEGMENT;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.top.model.BaseEntity;
import com.dianping.cat.consumer.top.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Segment extends BaseEntity<Segment> {
   @Setter
   private Integer id;

   @Setter
   private long error;

   @Setter
   private long url;

   @Setter
   private double urlDuration;

   @Setter
   private long service;

   @Setter
   private double serviceDuration;

   @Setter
   private long sql;

   @Setter
   private double sqlDuration;

   @Setter
   private long call;

   @Setter
   private double callDuration;

   @Setter
   private long cache;

   @Setter
   private double cacheDuration;

   @Setter
   private long urlError;

   @Setter
   private double urlSum;

   @Setter
   private long serviceError;

   @Setter
   private double serviceSum;

   @Setter
   private long sqlError;

   @Setter
   private double sqlSum;

   @Setter
   private long callError;

   @Setter
   private double callSum;

   @Setter
   private long cacheError;

   @Setter
   private double cacheSum;

   private Map<String, Error> errors = new LinkedHashMap<String, Error>();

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

   public long getCache() {
      return cache;
   }

   public double getCacheDuration() {
      return cacheDuration;
   }

   public long getCacheError() {
      return cacheError;
   }

   public double getCacheSum() {
      return cacheSum;
   }

   public long getCall() {
      return call;
   }

   public double getCallDuration() {
      return callDuration;
   }

   public long getCallError() {
      return callError;
   }

   public double getCallSum() {
      return callSum;
   }

   public long getError() {
      return error;
   }

   public Map<String, Error> getErrors() {
      return errors;
   }

   public Integer getId() {
      return id;
   }

   public Map<String, Machine> getMachines() {
      return machines;
   }

   public long getService() {
      return service;
   }

   public double getServiceDuration() {
      return serviceDuration;
   }

   public long getServiceError() {
      return serviceError;
   }

   public double getServiceSum() {
      return serviceSum;
   }

   public long getSql() {
      return sql;
   }

   public double getSqlDuration() {
      return sqlDuration;
   }

   public long getSqlError() {
      return sqlError;
   }

   public double getSqlSum() {
      return sqlSum;
   }

   public long getUrl() {
      return url;
   }

   public double getUrlDuration() {
      return urlDuration;
   }

   public long getUrlError() {
      return urlError;
   }

   public double getUrlSum() {
      return urlSum;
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
