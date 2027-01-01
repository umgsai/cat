package com.dianping.cat.consumer.state.model.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.consumer.state.model.entity.Detail;
import com.dianping.cat.consumer.state.model.entity.Machine;
import com.dianping.cat.consumer.state.model.entity.Message;
import com.dianping.cat.consumer.state.model.entity.ProcessDomain;
import com.dianping.cat.consumer.state.model.entity.StateReport;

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
   public boolean onDetail(final ProcessDomain parent, final Detail detail) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addDetail(detail);
            }
         });
      } else {
         parent.addDetail(detail);
      }

      return true;
   }

   @Override
   public boolean onMachine(final StateReport parent, final Machine machine) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addMachine(machine);
            }
         });
      } else {
         parent.addMachine(machine);
      }

      return true;
   }

   @Override
   public boolean onMessage(final Machine parent, final Message message) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addMessage(message);
            }
         });
      } else {
         parent.addMessage(message);
      }

      return true;
   }

   @Override
   public boolean onProcessDomain(final Machine parent, final ProcessDomain processDomain) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addProcessDomain(processDomain);
            }
         });
      } else {
         parent.addProcessDomain(processDomain);
      }

      return true;
   }
}
