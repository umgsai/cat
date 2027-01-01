package com.dianping.cat.home.server.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.home.server.entity.Group;
import com.dianping.cat.home.server.entity.Item;
import com.dianping.cat.home.server.entity.Segment;
import com.dianping.cat.home.server.entity.ServerMetricConfig;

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
   public boolean onGroup(final ServerMetricConfig parent, final Group group) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addGroup(group);
            }
         });
      } else {
         parent.addGroup(group);
      }

      return true;
   }

   @Override
   public boolean onItem(final Group parent, final Item item) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addItem(item);
            }
         });
      } else {
         parent.addItem(item);
      }

      return true;
   }

   @Override
   public boolean onSegment(final Item parent, final Segment segment) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addSegment(segment);
            }
         });
      } else {
         parent.addSegment(segment);
      }

      return true;
   }
}
