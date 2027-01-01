package com.dianping.cat.consumer.event.model.transform;

import java.util.Stack;

import com.dianping.cat.consumer.event.model.IEntity;
import com.dianping.cat.consumer.event.model.IVisitor;
import com.dianping.cat.consumer.event.model.entity.EventReport;
import com.dianping.cat.consumer.event.model.entity.GraphTrend;
import com.dianping.cat.consumer.event.model.entity.Machine;
import com.dianping.cat.consumer.event.model.entity.EventName;
import com.dianping.cat.consumer.event.model.entity.Range;
import com.dianping.cat.consumer.event.model.entity.StatusCode;
import com.dianping.cat.consumer.event.model.entity.EventType;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private EventReport eventReport;

   public DefaultMerger() {
   }

   public DefaultMerger(EventReport eventReport) {
      this.eventReport = eventReport;
      objs.push(eventReport);
   }

   public EventReport getEventReport() {
      return eventReport;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeEventReport(EventReport to, EventReport from) {
      to.mergeAttributes(from);
      to.getDomainNames().addAll(from.getDomainNames());
      to.getIps().addAll(from.getIps());
   }

   protected void mergeGraphTrend(GraphTrend to, GraphTrend from) {
      to.mergeAttributes(from);
   }

   protected void mergeMachine(Machine to, Machine from) {
      to.mergeAttributes(from);
   }

   protected void mergeName(EventName to, EventName from) {
      to.mergeAttributes(from);
      to.setSuccessMessageUrl(from.getSuccessMessageUrl());
      to.setFailMessageUrl(from.getFailMessageUrl());
   }

   protected void mergeRange(Range to, Range from) {
      to.mergeAttributes(from);
   }

   protected void mergeStatusCode(StatusCode to, StatusCode from) {
      to.mergeAttributes(from);
   }

   protected void mergeType(EventType to, EventType from) {
      to.mergeAttributes(from);
      to.setSuccessMessageUrl(from.getSuccessMessageUrl());
      to.setFailMessageUrl(from.getFailMessageUrl());
   }

   @Override
   public void visitEventReport(EventReport from) {
      EventReport to = (EventReport) objs.peek();

      mergeEventReport(to, from);
      visitEventReportChildren(to, from);
   }

   protected void visitEventReportChildren(EventReport to, EventReport from) {
      for (Machine source : from.getMachines().values()) {
         Machine target = to.findMachine(source.getIp());

         if (target == null) {
            target = new Machine(source.getIp());
            to.addMachine(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitGraphTrend(GraphTrend from) {
      GraphTrend to = (GraphTrend) objs.peek();

      mergeGraphTrend(to, from);
      visitGraphTrendChildren(to, from);
   }

   protected void visitGraphTrendChildren(GraphTrend to, GraphTrend from) {
   }

   @Override
   public void visitMachine(Machine from) {
      Machine to = (Machine) objs.peek();

      mergeMachine(to, from);
      visitMachineChildren(to, from);
   }

   protected void visitMachineChildren(Machine to, Machine from) {
      for (EventType source : from.getTypes().values()) {
         EventType target = to.findType(source.getId());

         if (target == null) {
            target = new EventType(source.getId());
            to.addType(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitName(EventName from) {
      EventName to = (EventName) objs.peek();

      mergeName(to, from);
      visitNameChildren(to, from);
   }

   protected void visitNameChildren(EventName to, EventName from) {
      for (Range source : from.getRanges().values()) {
         Range target = to.findRange(source.getValue());

         if (target == null) {
            target = new Range(source.getValue());
            to.addRange(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }

      if (from.getGraphTrend() != null) {
         GraphTrend target = to.getGraphTrend();

         if (target == null) {
            GraphTrend source = from.getGraphTrend();

            target = new GraphTrend(source.getDuration());
            to.setGraphTrend(target);
         }

         objs.push(target);
         from.getGraphTrend().accept(this);
         objs.pop();
      }

      for (StatusCode source : from.getStatusCodes().values()) {
         StatusCode target = to.findStatusCode(source.getId());

         if (target == null) {
            target = new StatusCode(source.getId());
            to.addStatusCode(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitRange(Range from) {
      Range to = (Range) objs.peek();

      mergeRange(to, from);
      visitRangeChildren(to, from);
   }

   protected void visitRangeChildren(Range to, Range from) {
   }

   @Override
   public void visitStatusCode(StatusCode from) {
      StatusCode to = (StatusCode) objs.peek();

      mergeStatusCode(to, from);
      visitStatusCodeChildren(to, from);
   }

   protected void visitStatusCodeChildren(StatusCode to, StatusCode from) {
   }

   @Override
   public void visitType(EventType from) {
      EventType to = (EventType) objs.peek();

      mergeType(to, from);
      visitTypeChildren(to, from);
   }

   protected void visitTypeChildren(EventType to, EventType from) {
      for (EventName source : from.getNames().values()) {
         EventName target = to.findName(source.getId());

         if (target == null) {
            target = new EventName(source.getId());
            to.addName(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }

      if (from.getGraphTrend() != null) {
         GraphTrend target = to.getGraphTrend();

         if (target == null) {
            GraphTrend source = from.getGraphTrend();

            target = new GraphTrend(source.getDuration());
            to.setGraphTrend(target);
         }

         objs.push(target);
         from.getGraphTrend().accept(this);
         objs.pop();
      }
   }
}
