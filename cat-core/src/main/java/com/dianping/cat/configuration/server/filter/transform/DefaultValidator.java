package com.dianping.cat.configuration.server.filter.transform;

import static com.dianping.cat.configuration.server.filter.Constants.ATTR_ID;
import static com.dianping.cat.configuration.server.filter.Constants.ENTITY_CRASH_LOG_DOMAIN;
import static com.dianping.cat.configuration.server.filter.Constants.ENTITY_SERVER_FILTER_CONFIG;

import java.util.Stack;

import com.dianping.cat.configuration.server.filter.IVisitor;
import com.dianping.cat.configuration.server.filter.entity.AtomicTreeConfig;
import com.dianping.cat.configuration.server.filter.entity.CrashLogDomain;
import com.dianping.cat.configuration.server.filter.entity.ServerFilterConfig;

public class DefaultValidator implements IVisitor {

   private Path path = new Path();
   
   protected void assertRequired(String name, Object value) {
      if (value == null) {
         throw new RuntimeException(String.format("%s at path(%s) is required!", name, path));
      }
   }

   @Override
   public void visitAtomicTreeConfig(AtomicTreeConfig atomicTreeConfig) {
   }

   @Override
   public void visitCrashLogDomain(CrashLogDomain crashLogDomain) {
      path.down(ENTITY_CRASH_LOG_DOMAIN);

      assertRequired(ATTR_ID, crashLogDomain.getId());

      path.up(ENTITY_CRASH_LOG_DOMAIN);
   }

   @Override
   public void visitServerFilterConfig(ServerFilterConfig serverFilterConfig) {
      path.down(ENTITY_SERVER_FILTER_CONFIG);

      visitServerFilterConfigChildren(serverFilterConfig);

      path.up(ENTITY_SERVER_FILTER_CONFIG);
   }

   protected void visitServerFilterConfigChildren(ServerFilterConfig serverFilterConfig) {
      for (CrashLogDomain crashLogDomain : serverFilterConfig.getCrashLogDomains().values()) {
         visitCrashLogDomain(crashLogDomain);
      }

      if (serverFilterConfig.getAtomicTreeConfig() != null) {
         visitAtomicTreeConfig(serverFilterConfig.getAtomicTreeConfig());
      }
   }

   static class Path {
      private Stack<String> sections = new Stack<String>();

      public Path down(String nextSection) {
         sections.push(nextSection);

         return this;
      }

      @Override
      public String toString() {
         StringBuilder sb = new StringBuilder();

         for (String section : sections) {
            sb.append('/').append(section);
         }

         return sb.toString();
      }

      public Path up(String currentSection) {
         if (sections.isEmpty() || !sections.peek().equals(currentSection)) {
            throw new RuntimeException("INTERNAL ERROR: stack mismatched!");
         }

         sections.pop();
         return this;
      }
   }
}
