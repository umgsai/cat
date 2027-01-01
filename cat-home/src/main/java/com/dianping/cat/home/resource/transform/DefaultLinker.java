package com.dianping.cat.home.resource.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.home.resource.entity.Resource;
import com.dianping.cat.home.resource.entity.ResourceConfig;

public class DefaultLinker implements ILinker {
   @SuppressWarnings("unused")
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
   public boolean onResource(final ResourceConfig parent, final Resource resource) {
      parent.addResource(resource);
      return true;
   }
}
