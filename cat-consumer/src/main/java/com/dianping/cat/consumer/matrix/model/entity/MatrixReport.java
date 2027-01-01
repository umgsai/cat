package com.dianping.cat.consumer.matrix.model.entity;

import static com.dianping.cat.consumer.matrix.model.Constants.ATTR_DOMAIN;
import static com.dianping.cat.consumer.matrix.model.Constants.ENTITY_MATRIX_REPORT;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

import com.dianping.cat.consumer.matrix.model.BaseEntity;
import com.dianping.cat.consumer.matrix.model.IVisitor;

import lombok.Setter;
import lombok.experimental.Accessors;

@Accessors(chain = true)
public class MatrixReport extends BaseEntity<MatrixReport> {
   @Setter
   private String domain;

   @Setter
   private java.util.Date startTime;

   @Setter
   private java.util.Date endTime;

   private Set<String> domainNames = new LinkedHashSet<String>();

   private Map<String, Matrix> matrixs = new LinkedHashMap<String, Matrix>();

   public MatrixReport() {
   }

   public MatrixReport(String domain) {
      this.domain = domain;
   }

   @Override
   public void accept(IVisitor visitor) {
      visitor.visitMatrixReport(this);
   }

   public MatrixReport addDomain(String domain) {
      domainNames.add(domain);
      return this;
   }

   public MatrixReport addMatrix(Matrix matrix) {
      matrixs.put(matrix.getName(), matrix);
      return this;
   }

   @Override
   public boolean equals(Object obj) {
      if (obj instanceof MatrixReport) {
         MatrixReport _o = (MatrixReport) obj;

         if (!equals(getDomain(), _o.getDomain())) {
            return false;
         }

         return true;
      }

      return false;
   }

   public Matrix findMatrix(String name) {
      return matrixs.get(name);
   }

   public Matrix findOrCreateMatrix(String name) {
      Matrix matrix = matrixs.get(name);

      if (matrix == null) {
         synchronized (matrixs) {
            matrix = matrixs.get(name);

            if (matrix == null) {
               matrix = new Matrix(name);
               matrixs.put(name, matrix);
            }
         }
      }

      return matrix;
   }

   public String getDomain() {
      return domain;
   }

   public Set<String> getDomainNames() {
      return domainNames;
   }

   public java.util.Date getEndTime() {
      return endTime;
   }

   public Map<String, Matrix> getMatrixs() {
      return matrixs;
   }

   public java.util.Date getStartTime() {
      return startTime;
   }

   @Override
   public int hashCode() {
      int hash = 0;

      hash = hash * 31 + (domain == null ? 0 : domain.hashCode());

      return hash;
   }

   @Override
   public void mergeAttributes(MatrixReport other) {
      assertAttributeEquals(other, ENTITY_MATRIX_REPORT, ATTR_DOMAIN, domain, other.getDomain());

      if (other.getStartTime() != null) {
         startTime = other.getStartTime();
      }

      if (other.getEndTime() != null) {
         endTime = other.getEndTime();
      }
   }

   public Matrix removeMatrix(String name) {
      return matrixs.remove(name);
   }

}
