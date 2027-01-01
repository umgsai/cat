package com.dianping.cat.configuration.server.filter.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.configuration.server.filter.entity.AtomicTreeConfig;
import com.dianping.cat.configuration.server.filter.entity.CrashLogDomain;
import com.dianping.cat.configuration.server.filter.entity.ServerFilterConfig;

public class DefaultLinker implements ILinker {
   private boolean deferrable;

   private List<Runnable> deferedJobs = new ArrayList<Runnable>();

   public DefaultLinker(boolean deferrable) {
      this.deferrable = deferrable;
   }

   public void finish() {
      for (Runnable job : deferedJobs) {
         job.run();
      }
   }

   @Override
   public boolean onAtomicTreeConfig(final ServerFilterConfig parent, final AtomicTreeConfig atomicTreeConfig) {
      parent.setAtomicTreeConfig(atomicTreeConfig);
      return true;
   }

   @Override
   public boolean onCrashLogDomain(final ServerFilterConfig parent, final CrashLogDomain crashLogDomain) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addCrashLogDomain(crashLogDomain);
            }
         });
      } else {
         parent.addCrashLogDomain(crashLogDomain);
      }

      return true;
   }
}
