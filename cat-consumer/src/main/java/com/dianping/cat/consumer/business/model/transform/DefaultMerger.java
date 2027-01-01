package com.dianping.cat.consumer.business.model.transform;

import java.util.Stack;

import com.dianping.cat.consumer.business.model.IEntity;
import com.dianping.cat.consumer.business.model.IVisitor;
import com.dianping.cat.consumer.business.model.entity.BusinessItem;
import com.dianping.cat.consumer.business.model.entity.BusinessReport;
import com.dianping.cat.consumer.business.model.entity.Segment;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private BusinessReport businessReport;

   public DefaultMerger() {
   }

   public DefaultMerger(BusinessReport businessReport) {
      this.businessReport = businessReport;
      objs.push(businessReport);
   }

   public BusinessReport getBusinessReport() {
      return businessReport;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeBusinessItem(BusinessItem to, BusinessItem from) {
      to.mergeAttributes(from);
   }

   protected void mergeBusinessReport(BusinessReport to, BusinessReport from) {
      to.mergeAttributes(from);
   }

   protected void mergeSegment(Segment to, Segment from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitBusinessItem(BusinessItem from) {
      BusinessItem to = (BusinessItem) objs.peek();

      mergeBusinessItem(to, from);
      visitBusinessItemChildren(to, from);
   }

   protected void visitBusinessItemChildren(BusinessItem to, BusinessItem from) {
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
   public void visitBusinessReport(BusinessReport from) {
      BusinessReport to = (BusinessReport) objs.peek();

      mergeBusinessReport(to, from);
      visitBusinessReportChildren(to, from);
   }

   protected void visitBusinessReportChildren(BusinessReport to, BusinessReport from) {
      for (BusinessItem source : from.getBusinessItems().values()) {
         BusinessItem target = to.findBusinessItem(source.getId());

         if (target == null) {
            target = new BusinessItem(source.getId());
            to.addBusinessItem(target);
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
}
