package com.dianping.cat.consumer.storage.model.entity;

import static com.dianping.cat.consumer.storage.model.Constants.ATTR_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_SQL;

import com.dianping.cat.consumer.storage.model.BaseEntity;
import com.dianping.cat.consumer.storage.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Sql extends BaseEntity<Sql> {
   @Setter
   private String id;

   @Setter
   private String statement;

   @Setter
   private int count;

   public Sql() {
   }

   public Sql(String id) {
      this.id = id;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitSql(this);
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Sql) {
         Sql _o = (Sql) obj;

         if (!equals(getId(), _o.getId())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public int getCount() {
      return count;
   }

   public String getId() {
      return id;
   }

   public String getStatement() {
      return statement;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (id == null ? 0 : id.hashCode());

      return hash;
   }

   public Sql incCount() {
      count++;
      return this;
   }

   public Sql incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Sql other) {
      assertAttributeEquals(other, ENTITY_SQL, ATTR_ID, id, other.getId());

      if (other.getStatement() != null) {
         statement = other.getStatement();
      }

      count = other.getCount();
   }

}
