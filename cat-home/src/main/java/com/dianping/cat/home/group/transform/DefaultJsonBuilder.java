package com.dianping.cat.home.group.transform;

import static com.dianping.cat.home.group.Constants.ATTR_ID;
import static com.dianping.cat.home.group.Constants.ELEMENT_IPS;
import static com.dianping.cat.home.group.Constants.ENTITY_DOMAINS;
import static com.dianping.cat.home.group.Constants.ENTITY_GROUPS;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;

import com.dianping.cat.home.group.IEntity;
import com.dianping.cat.home.group.IVisitor;
import com.dianping.cat.home.group.entity.Domain;
import com.dianping.cat.home.group.entity.DomainGroup;
import com.dianping.cat.home.group.entity.Group;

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
      attributes(null, ATTR_ID, domain.getId());

      if (!domain.getGroups().isEmpty()) {
         objectBegin(ENTITY_GROUPS);

         for (Map.Entry<String, Group> e : domain.getGroups().entrySet()) {
            String key = String.valueOf(e.getKey());

            objectBegin(key);
            e.getValue().accept(visitor);
            objectEnd(key);
         }

         objectEnd(ENTITY_GROUPS);
      }
   }

   @Override
   public void visitDomainGroup(DomainGroup domainGroup) {

      if (!domainGroup.getDomains().isEmpty()) {
         objectBegin(ENTITY_DOMAINS);

         for (Map.Entry<String, Domain> e : domainGroup.getDomains().entrySet()) {
            String key = String.valueOf(e.getKey());

            objectBegin(key);
            e.getValue().accept(visitor);
            objectEnd(key);
         }

         objectEnd(ENTITY_DOMAINS);
      }
   }

   @Override
   public void visitGroup(Group group) {
      attributes(null, ATTR_ID, group.getId());

      if (!group.getIps().isEmpty()) {
         arrayBegin(ELEMENT_IPS);

         for (String ip : group.getIps()) {
            indent();
            sb.append('"').append(ip).append(compact ? "\"," : "\",\r\n");
         }

         arrayEnd(ELEMENT_IPS);
      }
   }
}
