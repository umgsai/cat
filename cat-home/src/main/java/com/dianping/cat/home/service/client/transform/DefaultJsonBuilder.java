package com.dianping.cat.home.service.client.transform;

import static com.dianping.cat.home.service.client.Constants.ATTR_AVG;
import static com.dianping.cat.home.service.client.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.service.client.Constants.ATTR_END_TIME;
import static com.dianping.cat.home.service.client.Constants.ATTR_FAILURECOUNT;
import static com.dianping.cat.home.service.client.Constants.ATTR_FAILUREPERCENT;
import static com.dianping.cat.home.service.client.Constants.ATTR_ID;
import static com.dianping.cat.home.service.client.Constants.ATTR_QPS;
import static com.dianping.cat.home.service.client.Constants.ATTR_SERVICE;
import static com.dianping.cat.home.service.client.Constants.ATTR_START_TIME;
import static com.dianping.cat.home.service.client.Constants.ATTR_SUM;
import static com.dianping.cat.home.service.client.Constants.ATTR_TIMEOUT;
import static com.dianping.cat.home.service.client.Constants.ATTR_TOTALCOUNT;
import static com.dianping.cat.home.service.client.Constants.ENTITY_DOMAINS;
import static com.dianping.cat.home.service.client.Constants.ENTITY_METHODS;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;

import com.dianping.cat.home.service.client.IEntity;
import com.dianping.cat.home.service.client.IVisitor;
import com.dianping.cat.home.service.client.entity.ClientReport;
import com.dianping.cat.home.service.client.entity.Domain;
import com.dianping.cat.home.service.client.entity.Method;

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
   public void visitClientReport(ClientReport clientReport) {
      attributes(null, ATTR_DOMAIN, clientReport.getDomain(), ATTR_START_TIME, toString(clientReport.getStartTime(), "yyyy-MM-dd HH:mm:ss"), ATTR_END_TIME, toString(clientReport.getEndTime(), "yyyy-MM-dd HH:mm:ss"));

      if (!clientReport.getDomains().isEmpty()) {
         objectBegin(ENTITY_DOMAINS);

         for (Map.Entry<String, Domain> e : clientReport.getDomains().entrySet()) {
            String key = String.valueOf(e.getKey());

            objectBegin(key);
            e.getValue().accept(visitor);
            objectEnd(key);
         }

         objectEnd(ENTITY_DOMAINS);
      }
   }

   @Override
   public void visitDomain(Domain domain) {
      attributes(null, ATTR_ID, domain.getId(), ATTR_TOTALCOUNT, domain.getTotalCount(), ATTR_FAILURECOUNT, domain.getFailureCount(), ATTR_FAILUREPERCENT, domain.getFailurePercent(), ATTR_SUM, domain.getSum(), ATTR_AVG, domain.getAvg());

      if (!domain.getMethods().isEmpty()) {
         objectBegin(ENTITY_METHODS);

         for (Map.Entry<String, Method> e : domain.getMethods().entrySet()) {
            String key = String.valueOf(e.getKey());

            objectBegin(key);
            e.getValue().accept(visitor);
            objectEnd(key);
         }

         objectEnd(ENTITY_METHODS);
      }
   }

   @Override
   public void visitMethod(Method method) {
      attributes(null, ATTR_ID, method.getId(), ATTR_SERVICE, method.getService(), ATTR_TOTALCOUNT, method.getTotalCount(), ATTR_FAILURECOUNT, method.getFailureCount(), ATTR_FAILUREPERCENT, method.getFailurePercent(), ATTR_SUM, method.getSum(), ATTR_AVG, method.getAvg(), ATTR_QPS, method.getQps(), ATTR_TIMEOUT, method.getTimeout());
   }
}
