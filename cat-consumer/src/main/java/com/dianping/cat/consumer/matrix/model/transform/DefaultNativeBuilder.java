package com.dianping.cat.consumer.matrix.model.transform;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.OutputStream;

import com.dianping.cat.consumer.matrix.model.IVisitor;
import com.dianping.cat.consumer.matrix.model.entity.Matrix;
import com.dianping.cat.consumer.matrix.model.entity.MatrixReport;
import com.dianping.cat.consumer.matrix.model.entity.Ratio;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultNativeBuilder implements IVisitor {

   private IVisitor visitor;

   private DataOutputStream out;

   public DefaultNativeBuilder(OutputStream out) {
      this(out, null);
   }

   public DefaultNativeBuilder(OutputStream out, IVisitor visitor) {
      this.out = new DataOutputStream(out);
      this.visitor = (visitor == null ? this : visitor);
   }

   public static byte[] build(MatrixReport matrixReport) {
      ByteArrayOutputStream out = new ByteArrayOutputStream(8192);

      build(matrixReport, out);
      return out.toByteArray();
   }

   public static void build(MatrixReport matrixReport, OutputStream out) {
      matrixReport.accept(new DefaultNativeBuilder(out));
   }

   @Override
   public void visitMatrix(Matrix matrix) {
      if (matrix.getType() != null) {
         writeTag(1, 1);
         writeString(matrix.getType());
      }

      if (matrix.getName() != null) {
         writeTag(2, 1);
         writeString(matrix.getName());
      }

      writeTag(3, 0);
      writeInt(matrix.getCount());

      writeTag(4, 0);
      writeLong(matrix.getTotalTime());

      if (matrix.getUrl() != null) {
         writeTag(5, 1);
         writeString(matrix.getUrl());
      }

      if (!matrix.getRatios().isEmpty()) {
         writeTag(33, 2);
         writeInt(matrix.getRatios().size());

         for (Ratio ratio : matrix.getRatios().values()) {
            ratio.accept(visitor);
         }
      }

      writeTag(63, 3);
   }

   @Override
   public void visitMatrixReport(MatrixReport matrixReport) {
      writeTag(63, 0);

      if (matrixReport.getDomain() != null) {
         writeTag(1, 1);
         writeString(matrixReport.getDomain());
      }

      if (matrixReport.getStartTime() != null) {
         writeTag(2, 1);
         writeDate(matrixReport.getStartTime());
      }

      if (matrixReport.getEndTime() != null) {
         writeTag(3, 1);
         writeDate(matrixReport.getEndTime());
      }

      if (matrixReport.getDomainNames() != null) {
         writeTag(4, 2);
         writeInt(matrixReport.getDomainNames().size());

         for (String domain : matrixReport.getDomainNames()) {
            writeString(domain);
         }
      }

      if (!matrixReport.getMatrixs().isEmpty()) {
         writeTag(33, 2);
         writeInt(matrixReport.getMatrixs().size());

         for (Matrix matrix : matrixReport.getMatrixs().values()) {
            matrix.accept(visitor);
         }
      }

      writeTag(63, 3);
   }

   @Override
   public void visitRatio(Ratio ratio) {
      if (ratio.getType() != null) {
         writeTag(1, 1);
         writeString(ratio.getType());
      }

      writeTag(2, 0);
      writeInt(ratio.getMin());

      writeTag(3, 0);
      writeInt(ratio.getMax());

      writeTag(4, 0);
      writeInt(ratio.getTotalCount());

      writeTag(5, 0);
      writeLong(ratio.getTotalTime());

      if (ratio.getUrl() != null) {
         writeTag(6, 1);
         writeString(ratio.getUrl());
      }

      writeTag(63, 3);
   }

   private void writeDate(java.util.Date value) {
      try {
         writeVarint(value.getTime());
      } catch (IOException e) {
         log.warn("Unable to write date in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private void writeInt(int value) {
      try {
         writeVarint(value & 0xFFFFFFFFL);
      } catch (IOException e) {
         log.warn("Unable to write int in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private void writeLong(long value) {
      try {
         writeVarint(value);
      } catch (IOException e) {
         log.warn("Unable to write long in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private void writeString(String value) {
      try {
         out.writeUTF(value);
      } catch (IOException e) {
         log.warn("Unable to write string in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private void writeTag(int field, int type) {
      try {
         out.writeByte((field << 2) + type);
      } catch (IOException e) {
         log.warn("Unable to write tag in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   protected void writeVarint(long value) throws IOException {
      while (true) {
         if ((value & ~0x7FL) == 0) {
            out.writeByte((byte) value);
            return;
         } else {
            out.writeByte(((byte) value & 0x7F) | 0x80);
            value >>>= 7;
         }
      }
   }
}
