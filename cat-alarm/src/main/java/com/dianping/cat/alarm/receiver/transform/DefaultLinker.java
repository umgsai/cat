package com.dianping.cat.alarm.receiver.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.alarm.receiver.entity.AlertConfig;
import com.dianping.cat.alarm.receiver.entity.Receiver;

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
   public boolean onReceiver(final AlertConfig parent, final Receiver receiver) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addReceiver(receiver);
            }
         });
      } else {
         parent.addReceiver(receiver);
      }

      return true;
   }
}
