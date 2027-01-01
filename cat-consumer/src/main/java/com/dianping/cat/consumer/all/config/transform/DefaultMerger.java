package com.dianping.cat.consumer.all.config.transform;

import java.util.Stack;

import com.dianping.cat.consumer.all.config.IEntity;
import com.dianping.cat.consumer.all.config.IVisitor;
import com.dianping.cat.consumer.all.config.entity.AllConfig;
import com.dianping.cat.consumer.all.config.entity.Name;
import com.dianping.cat.consumer.all.config.entity.Report;
import com.dianping.cat.consumer.all.config.entity.Type;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private AllConfig allConfig;

   public DefaultMerger() {
   }

   public DefaultMerger(AllConfig allConfig) {
      this.allConfig = allConfig;
      objs.push(allConfig);
   }

   public AllConfig getAllConfig() {
      return allConfig;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeAllConfig(AllConfig to, AllConfig from) {
      to.mergeAttributes(from);
   }

   protected void mergeName(Name to, Name from) {
      to.mergeAttributes(from);
   }

   protected void mergeReport(Report to, Report from) {
      to.mergeAttributes(from);
   }

   protected void mergeType(Type to, Type from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitAllConfig(AllConfig from) {
      AllConfig to = (AllConfig) objs.peek();

      mergeAllConfig(to, from);
      visitAllConfigChildren(to, from);
   }

   protected void visitAllConfigChildren(AllConfig to, AllConfig from) {
      for (Report source : from.getReports().values()) {
         Report target = to.findReport(source.getId());

         if (target == null) {
            target = new Report(source.getId());
            to.addReport(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitName(Name from) {
      Name to = (Name) objs.peek();

      mergeName(to, from);
      visitNameChildren(to, from);
   }

   protected void visitNameChildren(Name to, Name from) {
   }

   @Override
   public void visitReport(Report from) {
      Report to = (Report) objs.peek();

      mergeReport(to, from);
      visitReportChildren(to, from);
   }

   protected void visitReportChildren(Report to, Report from) {
      for (Type source : from.getTypes().values()) {
         Type target = to.findType(source.getId());

         if (target == null) {
            target = new Type(source.getId());
            to.addType(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitType(Type from) {
      Type to = (Type) objs.peek();

      mergeType(to, from);
      visitTypeChildren(to, from);
   }

   protected void visitTypeChildren(Type to, Type from) {
      for (Name source : from.getNameList()) {
         Name target = null;

         if (target == null) {
            target = new Name();
            to.addName(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }
}
