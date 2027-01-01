package com.dianping.cat.alarm.sender.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.alarm.sender.entity.Par;
import com.dianping.cat.alarm.sender.entity.Sender;
import com.dianping.cat.alarm.sender.entity.SenderConfig;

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
   public boolean onPar(final Sender parent, final Par par) {
      parent.addPar(par);
      return true;
   }

   @Override
   public boolean onSender(final SenderConfig parent, final Sender sender) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addSender(sender);
            }
         });
      } else {
         parent.addSender(sender);
      }

      return true;
   }
}
