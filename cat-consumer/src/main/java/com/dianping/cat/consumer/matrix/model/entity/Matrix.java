package com.dianping.cat.consumer.matrix.model.entity;

import static com.dianping.cat.consumer.matrix.model.Constants.ATTR_NAME;
import static com.dianping.cat.consumer.matrix.model.Constants.ENTITY_MATRIX;

import java.util.LinkedHashMap;
import java.util.Map;

import com.dianping.cat.consumer.matrix.model.BaseEntity;
import com.dianping.cat.consumer.matrix.model.IVisitor;

import lombok.Getter;
import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class Matrix extends BaseEntity<Matrix> {
   @Getter
   @Setter
   private String type;

   @Getter
   @Setter
   private String name;

   @Getter
   @Setter
   private int count;

   @Getter
   @Setter
   private long totalTime;

   @Getter
   @Setter
   private String url;

   @Getter
   private Map<String, Ratio> ratios = new LinkedHashMap<String, Ratio>();

   public Matrix() {
   }

   public Matrix(String name) {
      this.name = name;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMatrix(this);
   }

   public Matrix addRatio(Ratio ratio) {
      ratios.put(ratio.getType(), ratio);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof Matrix) {
         Matrix _o = (Matrix) obj;

         if (!equals(getName(), _o.getName())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Ratio findRatio(String type) {
      return ratios.get(type);
   }

   public Ratio findOrCreateRatio(String type) {
      Ratio ratio = ratios.get(type);

      if (ratio == null) {
         synchronized (ratios) {
            ratio = ratios.get(type);

            if (ratio == null) {
               ratio = new Ratio(type);
               ratios.put(type, ratio);
            }
         }
      }

      return ratio;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (name == null ? 0 : name.hashCode());

      return hash;
   }

   public Matrix incCount() {
      count++;
      return this;
   }

   public Matrix incCount(int count) {
      this.count += count;
      return this;
   }

   @Override
   public void mergeAttributes(Matrix other) {
      assertAttributeEquals(other, ENTITY_MATRIX, ATTR_NAME, name, other.getName());

      if (other.getType() != null) {
         type = other.getType();
      }

      count = other.getCount();

      totalTime = other.getTotalTime();

      if (other.getUrl() != null) {
         url = other.getUrl();
      }
   }

   public Ratio removeRatio(String type) {
      return ratios.remove(type);
   }

}
