package com.dianping.cat.home.jar.transform;

import static com.dianping.cat.home.jar.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.jar.Constants.ATTR_ENDTIME;
import static com.dianping.cat.home.jar.Constants.ATTR_ID;
import static com.dianping.cat.home.jar.Constants.ATTR_STARTTIME;
import static com.dianping.cat.home.jar.Constants.ATTR_VERSION;
import static com.dianping.cat.home.jar.Constants.ENTITY_DOMAIN;
import static com.dianping.cat.home.jar.Constants.ENTITY_JAR;
import static com.dianping.cat.home.jar.Constants.ENTITY_JAR_REPORT;
import static com.dianping.cat.home.jar.Constants.ENTITY_MACHINE;

import java.lang.reflect.Array;
import java.util.Collection;

import com.dianping.cat.home.jar.IEntity;
import com.dianping.cat.home.jar.IVisitor;
import com.dianping.cat.home.jar.entity.Domain;
import com.dianping.cat.home.jar.entity.Jar;
import com.dianping.cat.home.jar.entity.JarReport;
import com.dianping.cat.home.jar.entity.Machine;

public class DefaultXmlBuilder implements IVisitor {

   private IVisitor visitor = this;

   private int level;

   private StringBuilder sb;

   private boolean compact;

   public DefaultXmlBuilder() {
      this(false);
   }

   public DefaultXmlBuilder(boolean compact) {
      this(compact, new StringBuilder(4096));
   }

   public DefaultXmlBuilder(boolean compact, StringBuilder sb) {
      this.compact = compact;
      this.sb = sb;
      this.sb.append("<?xml version=\"1.0\" encoding=\"utf-8\"?>\r\n");
   }

   public String buildXml(IEntity<?> entity) {
      entity.accept(visitor);
      return sb.toString();
   }

   protected void endTag(String name) {
      level--;

      indent();
      sb.append("</").append(name).append(">\r\n");
   }

   protected String escape(Object value) {
      return escape(value, false);
   }
   
   protected String escape(Object value, boolean text) {
      if (value == null) {
         return null;
      }

      String str = toString(value);
      int len = str.length();
      StringBuilder sb = new StringBuilder(len + 16);

      for (int i = 0; i < len; i++) {
         final char ch = str.charAt(i);

         switch (ch) {
         case '<':
            sb.append("&lt;");
            break;
         case '>':
            sb.append("&gt;");
            break;
         case '&':
            sb.append("&amp;");
            break;
         case '"':
            if (!text) {
               sb.append("&quot;");
               break;
            }
         default:
            sb.append(ch);
            break;
         }
      }

      return sb.toString();
   }
   
   protected void indent() {
      if (!compact) {
         for (int i = level - 1; i >= 0; i--) {
            sb.append("   ");
         }
      }
   }

   protected void startTag(String name) {
      startTag(name, false, null);
   }
   
   protected void startTag(String name, boolean closed, java.util.Map<String, String> dynamicAttributes, Object... nameValues) {
      startTag(name, null, closed, dynamicAttributes, nameValues);
   }

   protected void startTag(String name, java.util.Map<String, String> dynamicAttributes, Object... nameValues) {
      startTag(name, null, false, dynamicAttributes, nameValues);
   }

   protected void startTag(String name, Object text, boolean closed, java.util.Map<String, String> dynamicAttributes, Object... nameValues) {
      indent();

      sb.append('<').append(name);

      int len = nameValues.length;

      for (int i = 0; i + 1 < len; i += 2) {
         Object attrName = nameValues[i];
         Object attrValue = nameValues[i + 1];

         if (attrValue != null) {
            sb.append(' ').append(attrName).append("=\"").append(escape(attrValue)).append('"');
         }
      }

      if (dynamicAttributes != null) {
         for (java.util.Map.Entry<String, String> e : dynamicAttributes.entrySet()) {
            sb.append(' ').append(e.getKey()).append("=\"").append(escape(e.getValue())).append('"');
         }
      }

      if (text != null && closed) {
         sb.append('>');
         sb.append(escape(text, true));
         sb.append("</").append(name).append(">\r\n");
      } else {
         if (closed) {
            sb.append('/');
         } else {
            level++;
         }
   
         sb.append(">\r\n");
      }
   }

   @SuppressWarnings("unchecked")
   protected String toString(Object value) {
      if (value instanceof String) {
         return (String) value;
      } else if (value instanceof Collection) {
         Collection<Object> list = (Collection<Object>) value;
         StringBuilder sb = new StringBuilder(32);
         boolean first = true;

         for (Object item : list) {
            if (first) {
               first = false;
            } else {
               sb.append(',');
            }

            if (item != null) {
               sb.append(item);
            }
         }

         return sb.toString();
      } else if (value.getClass().isArray()) {
         int len = Array.getLength(value);
         StringBuilder sb = new StringBuilder(32);
         boolean first = true;

         for (int i = 0; i < len; i++) {
            Object item = Array.get(value, i);

            if (first) {
               first = false;
            } else {
               sb.append(',');
            }

            if (item != null) {
               sb.append(item);
            }
         }
		
         return sb.toString();
      }
 
      return String.valueOf(value);
   }

   protected String toString(java.util.Date date, String format) {
      if (date != null) {
         return new java.text.SimpleDateFormat(format).format(date);
      } else {
         return null;
      }
   }

   @Override
   public void visitDomain(Domain domain) {
      startTag(ENTITY_DOMAIN, null, ATTR_ID, domain.getId());

      if (!domain.getMachines().isEmpty()) {
         for (Machine machine : domain.getMachines().values()) {
            machine.accept(visitor);
         }
      }

      endTag(ENTITY_DOMAIN);
   }

   @Override
   public void visitJar(Jar jar) {
      startTag(ENTITY_JAR, true, null, ATTR_ID, jar.getId(), ATTR_VERSION, jar.getVersion());
   }

   @Override
   public void visitJarReport(JarReport jarReport) {
      startTag(ENTITY_JAR_REPORT, null, ATTR_DOMAIN, jarReport.getDomain(), ATTR_STARTTIME, toString(jarReport.getStartTime(), "yyyy-MM-dd HH:mm:ss"), ATTR_ENDTIME, toString(jarReport.getEndTime(), "yyyy-MM-dd HH:mm:ss"));

      if (!jarReport.getDomains().isEmpty()) {
         for (Domain domain : jarReport.getDomains().values()) {
            domain.accept(visitor);
         }
      }

      endTag(ENTITY_JAR_REPORT);
   }

   @Override
   public void visitMachine(Machine machine) {
      startTag(ENTITY_MACHINE, null, ATTR_ID, machine.getId());

      if (!machine.getJars().isEmpty()) {
         for (Jar jar : machine.getJars()) {
            jar.accept(visitor);
         }
      }

      endTag(ENTITY_MACHINE);
   }
}
