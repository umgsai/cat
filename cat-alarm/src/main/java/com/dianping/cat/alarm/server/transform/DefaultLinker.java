package com.dianping.cat.alarm.server.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.alarm.server.entity.Condition;
import com.dianping.cat.alarm.server.entity.Rule;
import com.dianping.cat.alarm.server.entity.ServerAlarmRuleConfig;
import com.dianping.cat.alarm.server.entity.SubCondition;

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
   public boolean onCondition(final Rule parent, final Condition condition) {
      parent.addCondition(condition);
      return true;
   }

   @Override
   public boolean onRule(final ServerAlarmRuleConfig parent, final Rule rule) {
      parent.addRule(rule);
      return true;
   }

   @Override
   public boolean onSubCondition(final Condition parent, final SubCondition subCondition) {
      parent.addSubCondition(subCondition);
      return true;
   }
}
