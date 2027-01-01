package com.dianping.cat.home.group.transform;

import java.util.Stack;

import com.dianping.cat.home.group.IEntity;
import com.dianping.cat.home.group.IVisitor;
import com.dianping.cat.home.group.entity.Domain;
import com.dianping.cat.home.group.entity.DomainGroup;
import com.dianping.cat.home.group.entity.Group;

public class DefaultMerger implements IVisitor {

   private Stack<Object> objs = new Stack<Object>();

   private DomainGroup domainGroup;

   public DefaultMerger() {
   }

   public DefaultMerger(DomainGroup domainGroup) {
      this.domainGroup = domainGroup;
      objs.push(domainGroup);
   }

   public DomainGroup getDomainGroup() {
      return domainGroup;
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

   protected void mergeDomainGroup(DomainGroup to, DomainGroup from) {
      to.mergeAttributes(from);
   }

   protected void mergeGroup(Group to, Group from) {
      to.mergeAttributes(from);
      to.getIps().addAll(from.getIps());
   }

   @Override
   public void visitDomain(Domain from) {
      Domain to = (Domain) objs.peek();

      mergeDomain(to, from);
      visitDomainChildren(to, from);
   }

   protected void visitDomainChildren(Domain to, Domain from) {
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

   @Override
   public void visitDomainGroup(DomainGroup from) {
      DomainGroup to = (DomainGroup) objs.peek();

      mergeDomainGroup(to, from);
      visitDomainGroupChildren(to, from);
   }

   protected void visitDomainGroupChildren(DomainGroup to, DomainGroup from) {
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
   public void visitGroup(Group from) {
      Group to = (Group) objs.peek();

      mergeGroup(to, from);
      visitGroupChildren(to, from);
   }

   protected void visitGroupChildren(Group to, Group from) {
   }
}
