package com.dianping.cat.home.service.client.transform;

import java.util.Stack;

import com.dianping.cat.home.service.client.IEntity;
import com.dianping.cat.home.service.client.IVisitor;
import com.dianping.cat.home.service.client.entity.ClientReport;
import com.dianping.cat.home.service.client.entity.Domain;
import com.dianping.cat.home.service.client.entity.Method;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private ClientReport clientReport;

   public DefaultMerger() {
   }

   public DefaultMerger(ClientReport clientReport) {
      this.clientReport = clientReport;
      objs.push(clientReport);
   }

   public ClientReport getClientReport() {
      return clientReport;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeClientReport(ClientReport to, ClientReport from) {
      to.mergeAttributes(from);
   }

   protected void mergeDomain(Domain to, Domain from) {
      to.mergeAttributes(from);
   }

   protected void mergeMethod(Method to, Method from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitClientReport(ClientReport from) {
      ClientReport to = (ClientReport) objs.peek();

      mergeClientReport(to, from);
      visitClientReportChildren(to, from);
   }

   protected void visitClientReportChildren(ClientReport to, ClientReport from) {
      for (Domain source : from.getDomains().values()) {
         Domain target = to.findDomain(source.getId());

         if (target == null) {
            target = new Domain(source.getId());
            to.addDomain(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitDomain(Domain from) {
      Domain to = (Domain) objs.peek();

      mergeDomain(to, from);
      visitDomainChildren(to, from);
   }

   protected void visitDomainChildren(Domain to, Domain from) {
      for (Method source : from.getMethods().values()) {
         Method target = to.findMethod(source.getId());

         if (target == null) {
            target = new Method(source.getId());
            to.addMethod(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitMethod(Method from) {
      Method to = (Method) objs.peek();

      mergeMethod(to, from);
      visitMethodChildren(to, from);
   }

   protected void visitMethodChildren(Method to, Method from) {
   }
}
