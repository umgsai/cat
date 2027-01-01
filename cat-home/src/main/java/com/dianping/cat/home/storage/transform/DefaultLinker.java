package com.dianping.cat.home.storage.transform;

import java.util.ArrayList;
import java.util.List;
import com.dianping.cat.home.storage.entity.Link;
import com.dianping.cat.home.storage.entity.Storage;
import com.dianping.cat.home.storage.entity.StorageGroup;
import com.dianping.cat.home.storage.entity.StorageGroupConfig;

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
   public boolean onLink(final StorageGroup parent, final Link link) {
      parent.setLink(link);
      return true;
   }

   @Override
   public boolean onStorage(final StorageGroup parent, final Storage storage) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addStorage(storage);
            }
         });
      } else {
         parent.addStorage(storage);
      }

      return true;
   }

   @Override
   public boolean onStorageGroup(final StorageGroupConfig parent, final StorageGroup storageGroup) {
      if (deferrable) {
         deferedJobs.add(new Runnable() {
            @Override
            public void run() {
               parent.addStorageGroup(storageGroup);
            }
         });
      } else {
         parent.addStorageGroup(storageGroup);
      }

      return true;
   }
}
