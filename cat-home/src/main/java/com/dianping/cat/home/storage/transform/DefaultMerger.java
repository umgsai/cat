package com.dianping.cat.home.storage.transform;

import java.util.Stack;

import com.dianping.cat.home.storage.IEntity;
import com.dianping.cat.home.storage.IVisitor;
import com.dianping.cat.home.storage.entity.Link;
import com.dianping.cat.home.storage.entity.Storage;
import com.dianping.cat.home.storage.entity.StorageGroup;
import com.dianping.cat.home.storage.entity.StorageGroupConfig;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private StorageGroupConfig storageGroupConfig;

   public DefaultMerger() {
   }

   public DefaultMerger(StorageGroupConfig storageGroupConfig) {
      this.storageGroupConfig = storageGroupConfig;
      objs.push(storageGroupConfig);
   }

   public StorageGroupConfig getStorageGroupConfig() {
      return storageGroupConfig;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeLink(Link to, Link from) {
      to.mergeAttributes(from);
      to.getPars().addAll(from.getPars());
   }

   protected void mergeStorage(Storage to, Storage from) {
      to.mergeAttributes(from);
   }

   protected void mergeStorageGroup(StorageGroup to, StorageGroup from) {
      to.mergeAttributes(from);
   }

   protected void mergeStorageGroupConfig(StorageGroupConfig to, StorageGroupConfig from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitLink(Link from) {
      Link to = (Link) objs.peek();

      mergeLink(to, from);
      visitLinkChildren(to, from);
   }

   protected void visitLinkChildren(Link to, Link from) {
   }

   @Override
   public void visitStorage(Storage from) {
      Storage to = (Storage) objs.peek();

      mergeStorage(to, from);
      visitStorageChildren(to, from);
   }

   protected void visitStorageChildren(Storage to, Storage from) {
   }

   @Override
   public void visitStorageGroup(StorageGroup from) {
      StorageGroup to = (StorageGroup) objs.peek();

      mergeStorageGroup(to, from);
      visitStorageGroupChildren(to, from);
   }

   protected void visitStorageGroupChildren(StorageGroup to, StorageGroup from) {
      if (from.getLink() != null) {
         Link target = to.getLink();

         if (target == null) {
            target = new Link();
            to.setLink(target);
         }

         objs.push(target);
         from.getLink().accept(this);
         objs.pop();
      }

      for (Storage source : from.getStorages().values()) {
         Storage target = to.findStorage(source.getId());

         if (target == null) {
            target = new Storage(source.getId());
            to.addStorage(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitStorageGroupConfig(StorageGroupConfig from) {
      StorageGroupConfig to = (StorageGroupConfig) objs.peek();

      mergeStorageGroupConfig(to, from);
      visitStorageGroupConfigChildren(to, from);
   }

   protected void visitStorageGroupConfigChildren(StorageGroupConfig to, StorageGroupConfig from) {
      for (StorageGroup source : from.getStorageGroups().values()) {
         StorageGroup target = to.findStorageGroup(source.getId());

         if (target == null) {
            target = new StorageGroup(source.getId());
            to.addStorageGroup(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }
}
