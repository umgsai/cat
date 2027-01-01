package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_DOMAIN;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

public class Domain extends BaseEntity<Domain> {
   @Setter
   @Accessors(chain = true)
   private String id;

   private Map<String, Operation> operations = new LinkedHashMap<String, Operation>();

   private Map<String, Sql> sqls = new LinkedHashMap<String, Sql>();

   public Domain() {
   }

   public Domain(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitDomain(this);
   }

   public Domain addOperation(Operation operation) {
      operations.put(operation.getId(), operation);
      return this;
   }

   public Domain addSql(Sql sql) {
      sqls.put(sql.getId(), sql);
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

   public Operation findOperation(String id) {
      return operations.get(id);
   }

   public Sql findSql(String id) {
      return sqls.get(id);
   }

   public Operation findOrCreateOperation(String id) {
      Operation operation = operations.get(id);

      if (operation == null) {
         synchronized (operations) {
            operation = operations.get(id);

            if (operation == null) {
               operation = new Operation(id);
               operations.put(id, operation);
            }
         }
      }

      return operation;
   }

   public Sql findOrCreateSql(String id) {
      Sql sql = sqls.get(id);

      if (sql == null) {
         synchronized (sqls) {
            sql = sqls.get(id);

            if (sql == null) {
               sql = new Sql(id);
               sqls.put(id, sql);
            }
         }
      }

      return sql;
   }

   public String getId() {
      return id;
   }

   public Map<String, Operation> getOperations() {
      return operations;
   }

   public Map<String, Sql> getSqls() {
      return sqls;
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

   public Operation removeOperation(String id) {
      return operations.remove(id);
   }

   public Sql removeSql(String id) {
      return sqls.remove(id);
   }

}
