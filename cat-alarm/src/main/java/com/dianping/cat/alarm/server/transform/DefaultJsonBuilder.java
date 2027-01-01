package com.dianping.cat.alarm.server.transform;

import static com.dianping.cat.alarm.server.Constants.ATTR_ALERT_TYPE;
import static com.dianping.cat.alarm.server.Constants.ATTR_DURATION;
import static com.dianping.cat.alarm.server.Constants.ATTR_END_TIME;
import static com.dianping.cat.alarm.server.Constants.ATTR_ID;
import static com.dianping.cat.alarm.server.Constants.ATTR_INTERVAL;
import static com.dianping.cat.alarm.server.Constants.ATTR_START_TIME;
import static com.dianping.cat.alarm.server.Constants.ATTR_TYPE;
import static com.dianping.cat.alarm.server.Constants.ATTR_VALUE;
import static com.dianping.cat.alarm.server.Constants.ENTITY_CONDITIONS;
import static com.dianping.cat.alarm.server.Constants.ENTITY_RULES;
import static com.dianping.cat.alarm.server.Constants.ENTITY_SUB_CONDITIONS;

import java.lang.reflect.Array;
import java.util.Collection;
import java.util.Map;

import com.dianping.cat.alarm.server.IEntity;
import com.dianping.cat.alarm.server.IVisitor;
import com.dianping.cat.alarm.server.entity.Condition;
import com.dianping.cat.alarm.server.entity.Rule;
import com.dianping.cat.alarm.server.entity.ServerAlarmRuleConfig;
import com.dianping.cat.alarm.server.entity.SubCondition;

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
   public void visitCondition(Condition condition) {
      attributes(null, ATTR_INTERVAL, condition.getInterval(), ATTR_DURATION, condition.getDuration(), ATTR_ALERT_TYPE, condition.getAlertType());

      if (!condition.getSubConditions().isEmpty()) {
         arrayBegin(ENTITY_SUB_CONDITIONS);

         for (SubCondition subCondition : condition.getSubConditions()) {
            objectBegin(null);
            subCondition.accept(visitor);
            objectEnd(null);
         }

         arrayEnd(ENTITY_SUB_CONDITIONS);
      }
   }

   @Override
   public void visitRule(Rule rule) {
      attributes(null, ATTR_START_TIME, rule.getStartTime(), ATTR_END_TIME, rule.getEndTime());

      if (!rule.getConditions().isEmpty()) {
         arrayBegin(ENTITY_CONDITIONS);

         for (Condition condition : rule.getConditions()) {
            objectBegin(null);
            condition.accept(visitor);
            objectEnd(null);
         }

         arrayEnd(ENTITY_CONDITIONS);
      }
   }

   @Override
   public void visitServerAlarmRuleConfig(ServerAlarmRuleConfig serverAlarmRuleConfig) {
      attributes(null, ATTR_ID, serverAlarmRuleConfig.getId());

      if (!serverAlarmRuleConfig.getRules().isEmpty()) {
         arrayBegin(ENTITY_RULES);

         for (Rule rule : serverAlarmRuleConfig.getRules()) {
            objectBegin(null);
            rule.accept(visitor);
            objectEnd(null);
         }

         arrayEnd(ENTITY_RULES);
      }
   }

   @Override
   public void visitSubCondition(SubCondition subCondition) {
      attributes(null, ATTR_TYPE, subCondition.getType(), ATTR_VALUE, subCondition.getValue());
   }
}
