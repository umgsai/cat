package com.dianping.cat.alarm.rule.transform;

import static com.dianping.cat.alarm.rule.Constants.ATTR_ALERTTYPE;
import static com.dianping.cat.alarm.rule.Constants.ATTR_AVAILABLE;
import static com.dianping.cat.alarm.rule.Constants.ATTR_ENDTIME;
import static com.dianping.cat.alarm.rule.Constants.ATTR_ID;
import static com.dianping.cat.alarm.rule.Constants.ATTR_METRICITEMTEXT;
import static com.dianping.cat.alarm.rule.Constants.ATTR_MINUTE;
import static com.dianping.cat.alarm.rule.Constants.ATTR_MONITORAVG;
import static com.dianping.cat.alarm.rule.Constants.ATTR_MONITORCOUNT;
import static com.dianping.cat.alarm.rule.Constants.ATTR_MONITORSUM;
import static com.dianping.cat.alarm.rule.Constants.ATTR_PRODUCTTEXT;
import static com.dianping.cat.alarm.rule.Constants.ATTR_STARTTIME;
import static com.dianping.cat.alarm.rule.Constants.ATTR_TEXT;
import static com.dianping.cat.alarm.rule.Constants.ATTR_TITLE;
import static com.dianping.cat.alarm.rule.Constants.ATTR_TYPE;
import static com.dianping.cat.alarm.rule.Constants.ENTITY_CONDITIONS;
import static com.dianping.cat.alarm.rule.Constants.ENTITY_CONFIGS;
import static com.dianping.cat.alarm.rule.Constants.ENTITY_METRIC_ITEMS;
import static com.dianping.cat.alarm.rule.Constants.ENTITY_RULES;
import static com.dianping.cat.alarm.rule.Constants.ENTITY_SUB_CONDITIONS;

import java.io.EOFException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.List;
import java.util.Stack;

import org.apache.commons.lang3.StringUtils;

import com.dianping.cat.alarm.rule.IEntity;
import com.dianping.cat.alarm.rule.entity.Condition;
import com.dianping.cat.alarm.rule.entity.Config;
import com.dianping.cat.alarm.rule.entity.MetricItem;
import com.dianping.cat.alarm.rule.entity.MonitorRules;
import com.dianping.cat.alarm.rule.entity.Rule;
import com.dianping.cat.alarm.rule.entity.SubCondition;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultJsonParser {

   private DefaultLinker linker = new DefaultLinker(true);

   private Stack<String> tags = new Stack<String>();

   private Stack<Object> objs = new Stack<Object>();

   private List<Object> entities = new ArrayList<Object>();

   private Class<?> entityClass;

   private DefaultJsonParser(Class<?> entityClass) {
      this.entityClass = entityClass;
   }

   public static <T extends IEntity<T>> T parse(Class<T> entityClass, InputStream in) throws IOException {
      return parse(entityClass, new InputStreamReader(in, "utf-8"));
   }

   @SuppressWarnings("unchecked")
      public static <T extends IEntity<T>> T parse(Class<T> entityClass, Reader reader) throws IOException {
      DefaultJsonParser parser = new DefaultJsonParser(entityClass);

      parser.onArrayBegin();
      parser.parse(new JsonReader(reader));
      parser.onArrayEnd();

      if (parser.entities.isEmpty()) {
         return null;
      } else {
         return (T) parser.entities.get(0);
      }
   }

   public static <T extends IEntity<T>> T parse(Class<T> entityClass, String json) throws IOException {
      return parse(entityClass, new StringReader(json));
   }

   public static <T extends IEntity<T>> List<T> parseArray(Class<T> entityClass, InputStream in) throws Exception {
      return parseArray(entityClass, new InputStreamReader(in, "utf-8"));
   }

   @SuppressWarnings("unchecked")
   public static <T extends IEntity<T>> List<T> parseArray(Class<T> entityClass, Reader reader) throws Exception {
      DefaultJsonParser parser = new DefaultJsonParser(entityClass);

      parser.parse(new JsonReader(reader));
      return (List<T>) (List<?>) parser.entities;
   }

   public static <T extends IEntity<T>> List<T> parseArray(Class<T> entityClass, String json) throws Exception {
      return parseArray(entityClass, new StringReader(json));
   }


   @SuppressWarnings("unchecked")
   protected <T> T convert(Class<T> type, String value, T defaultValue) {
      if (StringUtils.isEmpty(value)) {
         return defaultValue;
      }

      if (type == Boolean.class) {
         return (T) Boolean.valueOf(value);
      } else if (type == Integer.class) {
         return (T) Integer.valueOf(value);
      } else if (type == Long.class) {
         return (T) Long.valueOf(value);
      } else if (type == Short.class) {
         return (T) Short.valueOf(value);
      } else if (type == Float.class) {
         return (T) Float.valueOf(value);
      } else if (type == Double.class) {
         return (T) Double.valueOf(value);
      } else if (type == Byte.class) {
         return (T) Byte.valueOf(value);
      } else if (type == Character.class) {
         return (T) (Character) value.charAt(0);
      } else {
         return (T) value;
      }
   }

   private Object createRootEntity() {
      try {
         Object entity = entityClass.newInstance();

         return entity;
      } catch (Exception e) {
         log.warn("DefaultJsonParser.createRootEntity failed.", e);
         throw new RuntimeException(String.format("Unable to create entity(%s) instance!", entityClass.getName()), e);
      }
   }

   private boolean isTopLevel() {
      return objs.size() == 1;
   }

   protected void onArrayBegin() {
      if (objs.isEmpty()) {
         objs.push(entities);
         tags.push("");
      } else {
         Object parent = objs.peek();
         String tag = tags.peek();

         if (parent instanceof Rule) {
            if (ENTITY_METRIC_ITEMS.equals(tag)) {
               objs.push(parent);
            } else if (ENTITY_CONFIGS.equals(tag)) {
               objs.push(parent);
            } else {
               throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
            }
         } else if (parent instanceof Config) {
            if (ENTITY_CONDITIONS.equals(tag)) {
               objs.push(parent);
            } else {
               throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
            }
         } else if (parent instanceof Condition) {
            if (ENTITY_SUB_CONDITIONS.equals(tag)) {
               objs.push(parent);
            } else {
               throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
            }
         } else {
            throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
         }
      }   }

   protected void onArrayEnd() {
      objs.pop();
      tags.pop();

   }
   protected void onName(String name) {
      tags.push(name);
   }

   protected void onObjectBegin() {
      if (isTopLevel()) {
         objs.push(createRootEntity());
         tags.push("");
      } else {
         Object parent = objs.peek();
         String tag = tags.peek();

         if (parent instanceof MonitorRules) {
            if (ENTITY_RULES.equals(tag)) {
               objs.push(parent);
            } else {
               String parentTag = tags.size() >= 2 ? tags.get(tags.size() - 2) : null;

               if (ENTITY_RULES.equals(parentTag)) {
                  Rule rules = new Rule();

                  linker.onRule((MonitorRules) parent, rules);
                  objs.push(rules);
               } else {
                  throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
               }
            }
         } else if (parent instanceof Rule) {
            if (ENTITY_METRIC_ITEMS.equals(tag)) {
               MetricItem metricItems = new MetricItem();

               linker.onMetricItem((Rule) parent, metricItems);
               objs.push(metricItems);
               tags.push("");
            } else if (ENTITY_CONFIGS.equals(tag)) {
               Config configs = new Config();

               linker.onConfig((Rule) parent, configs);
               objs.push(configs);
               tags.push("");
            } else {
               throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags)); ///
            }
         } else if (parent instanceof Config) {
            if (ENTITY_CONDITIONS.equals(tag)) {
               Condition conditions = new Condition();

               linker.onCondition((Config) parent, conditions);
               objs.push(conditions);
               tags.push("");
            } else {
               throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags)); ///
            }
         } else if (parent instanceof Condition) {
            if (ENTITY_SUB_CONDITIONS.equals(tag)) {
               SubCondition subConditions = new SubCondition();

               linker.onSubCondition((Condition) parent, subConditions);
               objs.push(subConditions);
               tags.push("");
            } else {
               throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags)); ///
            }
         } else {
            throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
         }
      }
   }

   protected void onObjectEnd() {
      tags.pop();

      Object entity = objs.pop();

      if (isTopLevel()) {
         entities.add(entity);
      }
   }

   protected void onValue(String value) {
      Object parent = objs.peek();
      String tag = tags.pop();

      if (parent instanceof MonitorRules) {
         parseForMonitorRules((MonitorRules) parent, tag, value);
      } else if (parent instanceof Rule) {
         parseForRule((Rule) parent, tag, value);
      } else if (parent instanceof MetricItem) {
         parseForMetricItem((MetricItem) parent, tag, value);
      } else if (parent instanceof Config) {
         parseForConfig((Config) parent, tag, value);
      } else if (parent instanceof Condition) {
         parseForCondition((Condition) parent, tag, value);
      } else if (parent instanceof SubCondition) {
         parseForSubCondition((SubCondition) parent, tag, value);
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) under %s!", tag, parent));
      }
   }

   private void parse(JsonReader reader) throws IOException {
      try {
         reader.parse(this);
      } catch (EOFException e) {
         log.warn("End of input in DefaultJsonParser.parse.", e);
         if (objs.size() > 1) {
            throw new EOFException(String.format("Unexpected end while parsing json! tags: %s.", tags));
         }
      }

      linker.finish();
   }

   public void parseForCondition(Condition condition, String tag, String value) {
      if (ENTITY_SUB_CONDITIONS.equals(tag)) {
         // do nothing here
      } else if (ATTR_MINUTE.equals(tag)) {
         condition.setMinute(convert(Integer.class, value, null));
      } else if (ATTR_TITLE.equals(tag)) {
         condition.setTitle(value);
      } else if (ATTR_ALERTTYPE.equals(tag)) {
         condition.setAlertType(value);
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, condition, tags));
      }
   }

   public void parseForConfig(Config config, String tag, String value) {
      if (ENTITY_CONDITIONS.equals(tag)) {
         // do nothing here
      } else if (ATTR_STARTTIME.equals(tag)) {
         config.setStarttime(value);
      } else if (ATTR_ENDTIME.equals(tag)) {
         config.setEndtime(value);
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, config, tags));
      }
   }

   public void parseForMetricItem(MetricItem metricItem, String tag, String value) {
      if (ATTR_MONITORCOUNT.equals(tag)) {
         metricItem.setMonitorCount(convert(Boolean.class, value, null));
      } else if (ATTR_MONITORSUM.equals(tag)) {
         metricItem.setMonitorSum(convert(Boolean.class, value, null));
      } else if (ATTR_MONITORAVG.equals(tag)) {
         metricItem.setMonitorAvg(convert(Boolean.class, value, null));
      } else if (ATTR_METRICITEMTEXT.equals(tag)) {
         metricItem.setMetricItemText(value);
      } else if (ATTR_PRODUCTTEXT.equals(tag)) {
         metricItem.setProductText(value);
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, metricItem, tags));
      }
   }

   public void parseForMonitorRules(MonitorRules monitorRules, String tag, String value) {
      if (ENTITY_RULES.equals(tag)) {
         // do nothing here
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, monitorRules, tags));
      }
   }

   public void parseForRule(Rule rule, String tag, String value) {
      if (ENTITY_METRIC_ITEMS.equals(tag) || ENTITY_CONFIGS.equals(tag)) {
         // do nothing here
      } else if (ATTR_ID.equals(tag)) {
         rule.setId(value);
      } else if (ATTR_AVAILABLE.equals(tag)) {
         rule.setAvailable(convert(Boolean.class, value, null));
      } else {
         rule.setDynamicAttribute(tag, value);
      }
   }

   public void parseForSubCondition(SubCondition subCondition, String tag, String value) {
      if (ATTR_TYPE.equals(tag)) {
         subCondition.setType(value);
      } else if (ATTR_TEXT.equals(tag)) {
         subCondition.setText(value);
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, subCondition, tags));
      }
   }


   static class JsonReader {
      private Reader reader;

      private char[] buffer = new char[2048];

      private int size;

      private int index;

      public JsonReader(Reader reader) {
         this.reader = reader;
      }

      private char next() throws IOException {
         if (index >= size) {
            size = reader.read(buffer);
            index = 0;

            if (size == -1) {
               throw new EOFException();
            }
         }

         return buffer[index++];
      }

      public void parse(DefaultJsonParser parser) throws IOException {
         StringBuilder sb = new StringBuilder();
         boolean flag = false;

         while (true) {
            char ch = next();

            switch (ch) {
            case ' ':
            case '\t':
            case '\r':
            case '\n':
               break;
            case '{':
               parser.onObjectBegin();
               flag = false;
               break;
            case '}':
               if (flag) { // have value
                  parser.onValue(sb.toString());
                  sb.setLength(0);
               }

               parser.onObjectEnd();
               flag = false;
               break;
            case '\'':
            case '"':
               while (true) {
                  char ch2 = next();

                  if (ch2 != ch) {
                     if (ch2 == '\\') {
                        char ch3 = next();

                        switch (ch3) {
                        case 't':
                        	sb.append('\t');
                        	break;
                        case 'r':
                        	sb.append('\r');
                        	break;
                        case 'n':
                        	sb.append('\n');
                        	break;
                        default:
                        	sb.append(ch3);
                        	break;
                        }
                     } else {
                        sb.append(ch2);
                     }
                  } else {
                     if (!flag) {
                        parser.onName(sb.toString());
                     } else {
                        parser.onValue(sb.toString());
                        flag = false;
                     }

                     sb.setLength(0);
                     break;
                  }
               }

               break;
            case ':':
               if (sb.length() != 0) {
                  parser.onName(sb.toString());
                  sb.setLength(0);
               }

               flag = true;
               break;
            case ',':
               if (sb.length() != 0) {
                  if (!flag) {
                     parser.onName(sb.toString());
                  } else {
                     parser.onValue(sb.toString());
                  }

                  sb.setLength(0);
               }

               flag = false;
               break;
            case '[':
               parser.onArrayBegin();
               flag = false;
               break;
            case ']':
               parser.onArrayEnd();
               flag = false;
               break;
            default:
               sb.append(ch);
               break;
            }
         }
      }
   }
}
