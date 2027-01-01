package com.dianping.cat.consumer.top.model.transform;

import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;

import com.dianping.cat.consumer.top.model.IVisitor;
import com.dianping.cat.consumer.top.model.entity.Domain;
import com.dianping.cat.consumer.top.model.entity.Error;
import com.dianping.cat.consumer.top.model.entity.Machine;
import com.dianping.cat.consumer.top.model.entity.Segment;
import com.dianping.cat.consumer.top.model.entity.TopReport;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultNativeParser implements IVisitor {

   private DefaultLinker linker = new DefaultLinker(true);

   private DataInputStream in;

   public DefaultNativeParser(InputStream in) {
      this.in = new DataInputStream(in);
   }

   public static TopReport parse(byte[] data) {
      return parse(new ByteArrayInputStream(data));
   }

   public static TopReport parse(InputStream in) {
      DefaultNativeParser parser = new DefaultNativeParser(in);
      TopReport topReport = new TopReport();

      try {
         topReport.accept(parser);
      } catch (RuntimeException e) {
         log.warn("Unable to finish parsing the binary model.", e);
         if (!(e.getCause() instanceof java.io.EOFException)) {
            throw e;
         }
      }
      
      parser.linker.finish();
      return topReport;
   }

   @Override
   public void visitDomain(Domain domain) {
      byte tag;

      while ((tag = readTag()) != -1) {
         visitDomainChildren(domain, (tag & 0xFF) >> 2, tag & 0x3);
      }
   }

   protected void visitDomainChildren(Domain domain, int _field, int _type) {
      switch (_field) {
         case 1:
            domain.setName(readString());
            break;
         case 33:
            if (_type == 1) { 
              Segment segment = new Segment();

              visitSegment(segment);
              linker.onSegment(domain, segment);
            } else if (_type == 2) {
               for (int i = readInt(); i > 0; i--) {
                 Segment segment = new Segment();

                 visitSegment(segment);
                 linker.onSegment(domain, segment);
               }
            }
            break;
      }
   }

   @Override
   public void visitError(Error error) {
      byte tag;

      while ((tag = readTag()) != -1) {
         visitErrorChildren(error, (tag & 0xFF) >> 2, tag & 0x3);
      }
   }

   protected void visitErrorChildren(Error error, int _field, int _type) {
      switch (_field) {
         case 1:
            error.setId(readString());
            break;
         case 2:
            error.setCount(readInt());
            break;
      }
   }

   @Override
   public void visitMachine(Machine machine) {
      byte tag;

      while ((tag = readTag()) != -1) {
         visitMachineChildren(machine, (tag & 0xFF) >> 2, tag & 0x3);
      }
   }

   protected void visitMachineChildren(Machine machine, int _field, int _type) {
      switch (_field) {
         case 1:
            machine.setId(readString());
            break;
         case 2:
            machine.setCount(readInt());
            break;
      }
   }

   @Override
   public void visitSegment(Segment segment) {
      byte tag;

      while ((tag = readTag()) != -1) {
         visitSegmentChildren(segment, (tag & 0xFF) >> 2, tag & 0x3);
      }
   }

   protected void visitSegmentChildren(Segment segment, int _field, int _type) {
      switch (_field) {
         case 1:
            segment.setId(readInt());
            break;
         case 2:
            segment.setError(readLong());
            break;
         case 3:
            segment.setUrl(readLong());
            break;
         case 4:
            segment.setUrlDuration(readDouble());
            break;
         case 5:
            segment.setService(readLong());
            break;
         case 6:
            segment.setServiceDuration(readDouble());
            break;
         case 7:
            segment.setSql(readLong());
            break;
         case 8:
            segment.setSqlDuration(readDouble());
            break;
         case 9:
            segment.setCall(readLong());
            break;
         case 10:
            segment.setCallDuration(readDouble());
            break;
         case 11:
            segment.setCache(readLong());
            break;
         case 12:
            segment.setCacheDuration(readDouble());
            break;
         case 13:
            segment.setUrlError(readLong());
            break;
         case 14:
            segment.setUrlSum(readDouble());
            break;
         case 15:
            segment.setServiceError(readLong());
            break;
         case 16:
            segment.setServiceSum(readDouble());
            break;
         case 17:
            segment.setSqlError(readLong());
            break;
         case 18:
            segment.setSqlSum(readDouble());
            break;
         case 19:
            segment.setCallError(readLong());
            break;
         case 20:
            segment.setCallSum(readDouble());
            break;
         case 21:
            segment.setCacheError(readLong());
            break;
         case 22:
            segment.setCacheSum(readDouble());
            break;
         case 33:
            if (_type == 1) { 
              Error error = new Error();

              visitError(error);
              linker.onError(segment, error);
            } else if (_type == 2) {
               for (int i = readInt(); i > 0; i--) {
                 Error error = new Error();

                 visitError(error);
                 linker.onError(segment, error);
               }
            }
            break;
         case 34:
            if (_type == 1) { 
              Machine machine = new Machine();

              visitMachine(machine);
              linker.onMachine(segment, machine);
            } else if (_type == 2) {
               for (int i = readInt(); i > 0; i--) {
                 Machine machine = new Machine();

                 visitMachine(machine);
                 linker.onMachine(segment, machine);
               }
            }
            break;
      }
   }

   @Override
   public void visitTopReport(TopReport topReport) {
      byte tag;

      if ((tag = readTag()) != -4) {
         throw new RuntimeException(String.format("Malformed payload, expected: %s, but was: %s!", -4, tag));
      }

      while ((tag = readTag()) != -1) {
         visitTopReportChildren(topReport, (tag & 0xFF) >> 2, tag & 0x3);
      }
   }

   protected void visitTopReportChildren(TopReport topReport, int _field, int _type) {
      switch (_field) {
         case 1:
            topReport.setDomain(readString());
            break;
         case 2:
            topReport.setStartTime(readDate());
            break;
         case 3:
            topReport.setEndTime(readDate());
            break;
         case 33:
            if (_type == 1) { 
              Domain domain = new Domain();

              visitDomain(domain);
              linker.onDomain(topReport, domain);
            } else if (_type == 2) {
               for (int i = readInt(); i > 0; i--) {
                 Domain domain = new Domain();

                 visitDomain(domain);
                 linker.onDomain(topReport, domain);
               }
            }
            break;
      }
   }

   private java.util.Date readDate() {
      try {
         return new java.util.Date(readVarint(64));
      } catch (IOException e) {
         log.warn("Unable to read date in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private double readDouble() {
      try {
         return Double.longBitsToDouble(readVarint(64));
      } catch (IOException e) {
         log.warn("Unable to read double in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private int readInt() {
      try {
         return (int) readVarint(32);
      } catch (IOException e) {
         log.warn("Unable to read int in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private long readLong() {
      try {
         return readVarint(64);
      } catch (IOException e) {
         log.warn("Unable to read long in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private String readString() {
      try {
         return in.readUTF();
      } catch (IOException e) {
         log.warn("Unable to read string in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   private byte readTag() {
      try {
         return in.readByte();
      } catch (IOException e) {
         log.warn("Unable to read tag in the binary model.", e);
         throw new RuntimeException(e);
      }
   }

   protected long readVarint(final int length) throws IOException {
      int shift = 0;
      long result = 0;

      while (shift < length) {
         final byte b = in.readByte();
         result |= (long) (b & 0x7F) << shift;
         if ((b & 0x80) == 0) {
            return result;
         }
         shift += 7;
      }

      throw new RuntimeException("Malformed variable int " + length + "!");
   }
}
