package com.dianping.cat.home.jar.transform;

import java.util.Stack;

import com.dianping.cat.home.jar.IEntity;
import com.dianping.cat.home.jar.IVisitor;
import com.dianping.cat.home.jar.entity.Domain;
import com.dianping.cat.home.jar.entity.Jar;
import com.dianping.cat.home.jar.entity.JarReport;
import com.dianping.cat.home.jar.entity.Machine;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private JarReport jarReport;

   public DefaultMerger() {
   }

   public DefaultMerger(JarReport jarReport) {
      this.jarReport = jarReport;
      objs.push(jarReport);
   }

   public JarReport getJarReport() {
      return jarReport;
   }

   protected Stack<Object> getObjects() {
      return objs;
   }

   public <T> void merge(IEntity<T> to, IEntity<T> from) {
      objs.push(to);
      from.accept(this);
      objs.pop();
   }

   protected void mergeDomain(Domain to, Domain from) {
      to.mergeAttributes(from);
   }

   protected void mergeJar(Jar to, Jar from) {
      to.mergeAttributes(from);
   }

   protected void mergeJarReport(JarReport to, JarReport from) {
      to.mergeAttributes(from);
   }

   protected void mergeMachine(Machine to, Machine from) {
      to.mergeAttributes(from);
   }

   @Override
   public void visitDomain(Domain from) {
      Domain to = (Domain) objs.peek();

      mergeDomain(to, from);
      visitDomainChildren(to, from);
   }

   protected void visitDomainChildren(Domain to, Domain from) {
      for (Machine source : from.getMachines().values()) {
         Machine target = to.findMachine(source.getId());

         if (target == null) {
            target = new Machine(source.getId());
            to.addMachine(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }

   @Override
   public void visitJar(Jar from) {
      Jar to = (Jar) objs.peek();

      mergeJar(to, from);
      visitJarChildren(to, from);
   }

   protected void visitJarChildren(Jar to, Jar from) {
   }

   @Override
   public void visitJarReport(JarReport from) {
      JarReport to = (JarReport) objs.peek();

      mergeJarReport(to, from);
      visitJarReportChildren(to, from);
   }

   protected void visitJarReportChildren(JarReport to, JarReport from) {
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
   public void visitMachine(Machine from) {
      Machine to = (Machine) objs.peek();

      mergeMachine(to, from);
      visitMachineChildren(to, from);
   }

   protected void visitMachineChildren(Machine to, Machine from) {
      for (Jar source : from.getJars()) {
         Jar target = null;

         if (target == null) {
            target = new Jar();
            to.addJar(target);
         }

         objs.push(target);
         source.accept(this);
         objs.pop();
      }
   }
}
