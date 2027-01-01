package com.dianping.cat.home.server.transform;

import java.util.Stack;

import com.dianping.cat.home.server.IEntity;
import com.dianping.cat.home.server.IVisitor;
import com.dianping.cat.home.server.entity.Group;
import com.dianping.cat.home.server.entity.Item;
import com.dianping.cat.home.server.entity.Segment;
import com.dianping.cat.home.server.entity.ServerMetricConfig;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private ServerMetricConfig serverMetricConfig;

   public DefaultMerger() {
   }

   public DefaultMerger(ServerMetricConfig serverMetricConfig) {
      this.serverMetricConfig = serverMetricConfig;
      objs.push(serverMetricConfig);
   }

   public ServerMetricConfig getServerMetricConfig() {
      return serverMetricConfig;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeGroup(Group to, Group from) {
      to.mergeAttributes(from);
   }

   protected void mergeItem(Item to, Item from) {
      to.mergeAttributes(from);
   }

   protected void mergeSegment(Segment to, Segment from) {
      to.mergeAttributes(from);
   }

   protected void mergeServerMetricConfig(ServerMetricConfig to, ServerMetricConfig from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitGroup(Group from) {
      Group to = (Group) objs.peek();

      mergeGroup(to, from);
      visitGroupChildren(to, from);
   }

   protected void visitGroupChildren(Group to, Group from) {
      for (Item source : from.getItems().values()) {
         Item target = to.findItem(source.getId());

         if (target == null) {
            target = new Item(source.getId());
            to.addItem(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitItem(Item from) {
      Item to = (Item) objs.peek();

      mergeItem(to, from);
      visitItemChildren(to, from);
   }

   protected void visitItemChildren(Item to, Item from) {
      for (Segment source : from.getSegments().values()) {
         Segment target = to.findSegment(source.getId());

         if (target == null) {
            target = new Segment(source.getId());
            to.addSegment(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitSegment(Segment from) {
      Segment to = (Segment) objs.peek();

      mergeSegment(to, from);
      visitSegmentChildren(to, from);
   }

   protected void visitSegmentChildren(Segment to, Segment from) {
   }

   @Override
   public void visitServerMetricConfig(ServerMetricConfig from) {
      ServerMetricConfig to = (ServerMetricConfig) objs.peek();

      mergeServerMetricConfig(to, from);
      visitServerMetricConfigChildren(to, from);
   }

   protected void visitServerMetricConfigChildren(ServerMetricConfig to, ServerMetricConfig from) {
      for (Group source : from.getGroups().values()) {
         Group target = to.findGroup(source.getId());

         if (target == null) {
            target = new Group(source.getId());
            to.addGroup(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }
}
