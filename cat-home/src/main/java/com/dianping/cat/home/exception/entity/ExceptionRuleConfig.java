package com.dianping.cat.home.exception.entity;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.exception.BaseEntity;
import com.dianping.cat.home.exception.IVisitor;

public class ExceptionRuleConfig extends BaseEntity<ExceptionRuleConfig> {
   private Map<String, ExceptionLimit> exceptionLimits = new LinkedHashMap<String, ExceptionLimit>();

   private Map<String, ExceptionExclude> exceptionExcludes = new LinkedHashMap<String, ExceptionExclude>();

   public ExceptionRuleConfig() {
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitExceptionRuleConfig(this);
   }

   public ExceptionRuleConfig addExceptionExclude(ExceptionExclude exceptionExclude) {
      exceptionExcludes.put(exceptionExclude.getId(), exceptionExclude);
      return this;
   }

   public ExceptionRuleConfig addExceptionLimit(ExceptionLimit exceptionLimit) {
      exceptionLimits.put(exceptionLimit.getId(), exceptionLimit);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof ExceptionRuleConfig) {
         ExceptionRuleConfig _o = (ExceptionRuleConfig) obj;

         if (!equals(getExceptionLimits(), _o.getExceptionLimits())) {
            return false;
         }

         if (!equals(getExceptionExcludes(), _o.getExceptionExcludes())) {
            return false;
         }


         return true;
      }

      return false;
   }

   public ExceptionExclude findExceptionExclude(String id) {
      return exceptionExcludes.get(id);
   }

   public ExceptionLimit findExceptionLimit(String id) {
      return exceptionLimits.get(id);
   }

   public ExceptionExclude findOrCreateExceptionExclude(String id) {
      ExceptionExclude exceptionExclude = exceptionExcludes.get(id);

      if (exceptionExclude == null) {
         synchronized (exceptionExcludes) {
            exceptionExclude = exceptionExcludes.get(id);

            if (exceptionExclude == null) {
               exceptionExclude = new ExceptionExclude(id);
               exceptionExcludes.put(id, exceptionExclude);
            }
         }
      }

      return exceptionExclude;
   }

   public ExceptionLimit findOrCreateExceptionLimit(String id) {
      ExceptionLimit exceptionLimit = exceptionLimits.get(id);

      if (exceptionLimit == null) {
         synchronized (exceptionLimits) {
            exceptionLimit = exceptionLimits.get(id);

            if (exceptionLimit == null) {
               exceptionLimit = new ExceptionLimit(id);
               exceptionLimits.put(id, exceptionLimit);
            }
         }
      }

      return exceptionLimit;
   }

   public Map<String, ExceptionExclude> getExceptionExcludes() {
      return exceptionExcludes;
   }

   public Map<String, ExceptionLimit> getExceptionLimits() {
      return exceptionLimits;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (exceptionLimits == null ? 0 : exceptionLimits.hashCode());
      hash = hash * 31 + (exceptionExcludes == null ? 0 : exceptionExcludes.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(ExceptionRuleConfig other) {
   }

   public ExceptionExclude removeExceptionExclude(String id) {
      return exceptionExcludes.remove(id);
   }

   public ExceptionLimit removeExceptionLimit(String id) {
      return exceptionLimits.remove(id);
   }

}
