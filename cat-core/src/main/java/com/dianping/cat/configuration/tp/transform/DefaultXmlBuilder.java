package com.dianping.cat.configuration.tp.transform;

import static com.dianping.cat.configuration.tp.Constants.ATTR_ID;
import static com.dianping.cat.configuration.tp.Constants.ELEMENT_TRANSACTION_TYPE;
import static com.dianping.cat.configuration.tp.Constants.ENTITY_DOMAIN;
import static com.dianping.cat.configuration.tp.Constants.ENTITY_TP_VALUE_STATISTIC_CONFIG;

import java.lang.reflect.Array;
import java.util.Collection;

import com.dianping.cat.configuration.tp.IEntity;
import com.dianping.cat.configuration.tp.IVisitor;
import com.dianping.cat.configuration.tp.entity.Domain;
import com.dianping.cat.configuration.tp.entity.TpValueStatisticConfig;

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

   protected void tagWithText(String name, String text, Object... nameValues) {
      if (text == null) {
         return;
      }
      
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

      sb.append(">");
      sb.append(escape(text, true));
      sb.append("</").append(name).append(">\r\n");
   }

   protected void element(String name, String text, String defaultValue, boolean escape) {
      if (text == null || text.equals(defaultValue)) {
         return;
      }
      
      indent();
      
      sb.append('<').append(name).append(">");
      
      if (escape) {
         sb.append(escape(text, true));
      } else {
         sb.append("<![CDATA[").append(text).append("]]>");
      }
      
      sb.append("</").append(name).append(">\r\n");
   }

   @Override
   public void visitDomain(Domain domain) {
      startTag(ENTITY_DOMAIN, null, ATTR_ID, domain.getId());

      if (!domain.getTransactionTypes().isEmpty()) {
         for (String transactionType : domain.getTransactionTypes()) {
            tagWithText(ELEMENT_TRANSACTION_TYPE, transactionType);
         }
      }

      endTag(ENTITY_DOMAIN);
   }

   @Override
   public void visitTpValueStatisticConfig(TpValueStatisticConfig tpValueStatisticConfig) {
      startTag(ENTITY_TP_VALUE_STATISTIC_CONFIG, null);

      if (!tpValueStatisticConfig.getDomains().isEmpty()) {
         for (Domain domain : tpValueStatisticConfig.getDomains().values()) {
            domain.accept(visitor);
         }
      }

      endTag(ENTITY_TP_VALUE_STATISTIC_CONFIG);
   }
}
