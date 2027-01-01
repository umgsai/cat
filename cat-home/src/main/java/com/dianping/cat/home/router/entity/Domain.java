package com.dianping.cat.home.router.entity;

import static com.dianping.cat.home.router.Constants.ATTR_ID;
import static com.dianping.cat.home.router.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.home.router.BaseEntity;
import com.dianping.cat.home.router.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

public class Domain extends BaseEntity<Domain> {
   @Getter
   @Setter
   @Accessors(chain = true)
   private String id;

   @Getter
   private Map<String, Group> groups = new LinkedHashMap<String, Group>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addGroup(Group group) {
      groups.put(group.getId(), group);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Domain) {
         Domain _o = (Domain) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Group findGroup(String id) {
      return groups.get(id);
   }

   public Group findOrCreateGroup(String id) {
      Group group = groups.get(id);

      if (group == null) {
         synchronized (groups) {
            group = groups.get(id);

            if (group == null) {
               group = new Group(id);
               groups.put(id, group);
            }
         }
      }

      return group;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(Domain other) {
      assertAttributeEquals(other, ENTITY_DOMAIN, ATTR_ID, id, other.getId());

   }

   public Group removeGroup(String id) {
      return groups.remove(id);
   }

}
