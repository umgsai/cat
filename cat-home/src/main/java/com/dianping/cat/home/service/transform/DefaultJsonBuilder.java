package com.dianping.cat.home.service.transform;

import static com.dianping.cat.home.service.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.service.Constants.ATTR_ENDTIME;
import static com.dianping.cat.home.service.Constants.ATTR_ID;
import static com.dianping.cat.home.service.Constants.ATTR_STARTTIME;
import static com.dianping.cat.home.service.Constants.ELEMENT_AVG;
import static com.dianping.cat.home.service.Constants.ELEMENT_FAILURECOUNT;
import static com.dianping.cat.home.service.Constants.ELEMENT_FAILUREPERCENT;
import static com.dianping.cat.home.service.Constants.ELEMENT_QPS;
import static com.dianping.cat.home.service.Constants.ELEMENT_SUM;
import static com.dianping.cat.home.service.Constants.ELEMENT_TOTALCOUNT;
import static com.dianping.cat.home.service.Constants.ENTITY_DOMAINS;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;

import com.dianping.cat.home.service.IEntity;
import com.dianping.cat.home.service.IVisitor;
import com.dianping.cat.home.service.entity.Domain;
import com.dianping.cat.home.service.entity.ServiceReport;

public class DefaultJsonBuilder implements IVisitor {

   private IVisitor visitor;

   private int level;

   private StringBuilder sb;

   private boolean compact;

   public DefaultJsonBuilder() {
      this(false);
   }

   public DefaultJsonBuilder(boolean compact) {
      this(compact, new StringBuilder(4096));
   }

   public DefaultJsonBuilder(boolean compact, StringBuilder sb) {
      this.compact = compact;
      this.sb = sb;
      visitor = this;
   }

   protected void arrayBegin(String name) {
      indent();
      sb.append('"').append(name).append(compact ? "\":[" : "\": [\r\n");
      level++;
   }

   protected void arrayEnd(String name) {
      level--;

      trimComma();
      indent();
      sb.append("],").append(compact ? "" : "\r\n");
   }

   protected void attributes(Map<String, String> dynamicAttributes, Object... nameValues) {
      int len = nameValues.length;

      for (int i = 0; i + 1 < len; i += 2) {
         Object attrName = nameValues[i];
         Object attrValue = nameValues[i + 1];

         if (attrValue != null) {
            if (attrValue instanceof Collection) {
               @SuppressWarnings("unchecked")
               Collection<Object> items = (Collection<Object>) attrValue;

               if (!items.isEmpty()) {
                  indent();
                  sb.append('"').append(attrName).append(compact ? "\":[" : "\": [");

                  for (Object item : items) {
                     sb.append(' ');
                     toString(sb, item);
                     sb.append(',');
                  }

                  sb.setLength(sb.length() - 1);
                  sb.append(compact ? "]," : " ],\r\n");
               }
            } else if (attrValue.getClass().isArray()) {
               int length = Array.getLength(attrValue);

               if (length > 0) {
                  indent();
                  sb.append('"').append(attrName).append(compact ? "\":[" : "\": [");

                  for (int j = 0; j < length; j++) {
                     Object item = Array.get(attrValue, j);
                     sb.append(' ');
                     toString(sb, item);
                     sb.append(',');
                  }

                  sb.setLength(sb.length() - 1);
                  sb.append(compact ? "]," : " ],\r\n");
               }
            } else {
               if (compact) {
                  sb.append('"').append(attrName).append("\":");
                  toString(sb, attrValue);
                  sb.append(",");
               } else {
                  indent();
                  sb.append('"').append(attrName).append("\": ");
                  toString(sb, attrValue);
                  sb.append(",\r\n");
               }
            }
         }
      }

      if (dynamicAttributes != null) {
         for (Map.Entry<String, String> e : dynamicAttributes.entrySet()) {
            if (compact) {
               sb.append('"').append(e.getKey()).append("\":");
               toString(sb, e.getValue());
               sb.append(",");
            } else {
               indent();
               sb.append('"').append(e.getKey()).append("\": ");
               toString(sb, e.getValue());
               sb.append(",\r\n");
            }
         }
      }
   }

   public String build(IEntity<?> entity) {
      objectBegin(null);
      entity.accept(this);
      objectEnd(null);
      trimComma();

      return sb.toString();
   }

   public String buildArray(Collection<? extends IEntity<?>> entities) {
      sb.append('[');

      if (entities != null) {
         for (IEntity<?> entity : entities) {
            objectBegin(null);
            entity.accept(this);
            objectEnd(null);
         }

         trimComma();
      }

      sb.append(']');

      return sb.toString();
   }

   protected void indent() {
      if (!compact) {
         for (int i = level - 1; i >= 0; i--) {
            sb.append("   ");
         }
      }
   }

   protected void objectBegin(String name) {
      indent();

      if (name == null) {
         sb.append("{").append(compact ? "" : "\r\n");
      } else {
         sb.append('"').append(name).append(compact ? "\":{" : "\": {\r\n");
      }

      level++;
   }

   protected void objectEnd(String name) {
      level--;

      trimComma();
      indent();
      sb.append(compact ? "}," : "},\r\n");
   }

   protected String toString(java.util.Date date, String format) {
      if (date != null) {
         return new java.text.SimpleDateFormat(format).format(date);
      } else {
         return null;
      }
   }

   protected void toString(StringBuilder sb, Object value) {
      if (value == null) {
         sb.append("null");
      } else if (value instanceof Boolean || value instanceof Number) {
         sb.append(value);
      } else {
         String val = value.toString();
         int len = val.length();

         sb.append('"');

         for (int i = 0; i < len; i++) {
            char ch = val.charAt(i);

            switch (ch) {
            case '\\':
            case '/':
            case '"':
               sb.append('\\').append(ch);
               break;
            case '\t':
               sb.append("\\t");
               break;
            case '\r':
               sb.append("\\r");
               break;
            case '\n':
               sb.append("\\n");
               break;
            default:
               sb.append(ch);
               break;
            }
         }

         sb.append('"');
      }
   }

   protected void trimComma() {
      int len = sb.length();

      if (compact) {
         if (len > 1 && sb.charAt(len - 1) == ',') {
            sb.replace(len - 1, len, "");
         }
      } else {
         if (len > 3 && sb.charAt(len - 3) == ',') {
            sb.replace(len - 3, len - 2, "");
         }
      }
   }

   @Override
   public void visitDomain(Domain domain) {
      attributes(null, ATTR_ID, domain.getId(), ELEMENT_TOTALCOUNT, domain.getTotalCount(), ELEMENT_FAILURECOUNT, domain.getFailureCount(), ELEMENT_FAILUREPERCENT, domain.getFailurePercent(), ELEMENT_SUM, domain.getSum(), ELEMENT_AVG, domain.getAvg(), ELEMENT_QPS, domain.getQps());
   }

   @Override
   public void visitServiceReport(ServiceReport serviceReport) {
      attributes(null, ATTR_STARTTIME, toString(serviceReport.getStartTime(), "yyyy-MM-dd HH:mm:ss"), ATTR_DOMAIN, serviceReport.getDomain(), ATTR_ENDTIME, toString(serviceReport.getEndTime(), "yyyy-MM-dd HH:mm:ss"));

      if (!serviceReport.getDomains().isEmpty()) {
         objectBegin(ENTITY_DOMAINS);

         for (Map.Entry<String, Domain> e : serviceReport.getDomains().entrySet()) {
            String key = String.valueOf(e.getKey());

            objectBegin(key);
            e.getValue().accept(visitor);
            objectEnd(key);
         }

         objectEnd(ENTITY_DOMAINS);
      }
   }
}
