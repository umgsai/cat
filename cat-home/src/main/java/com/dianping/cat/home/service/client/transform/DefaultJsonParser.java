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

import com.dianping.cat.home.service.client.IEntity;
import com.dianping.cat.home.service.client.entity.ClientReport;
import com.dianping.cat.home.service.client.entity.Domain;
import com.dianping.cat.home.service.client.entity.Method;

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

         if (parent instanceof ClientReport) {
            if (ENTITY_DOMAINS.equals(tag)) {
               objs.push(parent);
            } else {
               String parentTag = tags.size() >= 2 ? tags.get(tags.size() - 2) : null;

               if (ENTITY_DOMAINS.equals(parentTag)) {
                  Domain domains = new Domain();

                  linker.onDomain((ClientReport) parent, domains);
                  objs.push(domains);
               } else {
                  throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
               }
            }
         } else if (parent instanceof Domain) {
            if (ENTITY_METHODS.equals(tag)) {
               objs.push(parent);
            } else {
               String parentTag = tags.size() >= 2 ? tags.get(tags.size() - 2) : null;

               if (ENTITY_METHODS.equals(parentTag)) {
                  Method methods = new Method();

                  linker.onMethod((Domain) parent, methods);
                  objs.push(methods);
               } else {
                  throw new RuntimeException(String.format("Unknown tag(%s) found at %s!", tag, tags));
               }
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

      if (parent instanceof ClientReport) {
         parseForClientReport((ClientReport) parent, tag, value);
      } else if (parent instanceof Domain) {
         parseForDomain((Domain) parent, tag, value);
      } else if (parent instanceof Method) {
         parseForMethod((Method) parent, tag, value);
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

   public void parseForClientReport(ClientReport clientReport, String tag, String value) {
      if (ENTITY_DOMAINS.equals(tag)) {
         // do nothing here
      } else if (ATTR_DOMAIN.equals(tag)) {
         clientReport.setDomain(value);
      } else if (ATTR_START_TIME.equals(tag)) {
         clientReport.setStartTime(toDate(value, "yyyy-MM-dd HH:mm:ss"));
      } else if (ATTR_END_TIME.equals(tag)) {
         clientReport.setEndTime(toDate(value, "yyyy-MM-dd HH:mm:ss"));
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, clientReport, tags));
      }
   }

   public void parseForDomain(Domain domain, String tag, String value) {
      if (ENTITY_METHODS.equals(tag)) {
         // do nothing here
      } else if (ATTR_ID.equals(tag)) {
         domain.setId(value);
      } else if (ATTR_TOTALCOUNT.equals(tag)) {
         domain.setTotalCount(convert(Long.class, value, 0L));
      } else if (ATTR_FAILURECOUNT.equals(tag)) {
         domain.setFailureCount(convert(Long.class, value, 0L));
      } else if (ATTR_FAILUREPERCENT.equals(tag)) {
         domain.setFailurePercent(convert(Double.class, value, 0.0));
      } else if (ATTR_SUM.equals(tag)) {
         domain.setSum(convert(Double.class, value, 0.0));
      } else if (ATTR_AVG.equals(tag)) {
         domain.setAvg(convert(Double.class, value, 0.0));
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, domain, tags));
      }
   }

   public void parseForMethod(Method method, String tag, String value) {
      if (ATTR_ID.equals(tag)) {
         method.setId(value);
      } else if (ATTR_SERVICE.equals(tag)) {
         method.setService(value);
      } else if (ATTR_TOTALCOUNT.equals(tag)) {
         method.setTotalCount(convert(Long.class, value, 0L));
      } else if (ATTR_FAILURECOUNT.equals(tag)) {
         method.setFailureCount(convert(Long.class, value, 0L));
      } else if (ATTR_FAILUREPERCENT.equals(tag)) {
         method.setFailurePercent(convert(Double.class, value, 0.0));
      } else if (ATTR_SUM.equals(tag)) {
         method.setSum(convert(Double.class, value, 0.0));
      } else if (ATTR_AVG.equals(tag)) {
         method.setAvg(convert(Double.class, value, 0.0));
      } else if (ATTR_QPS.equals(tag)) {
         method.setQps(convert(Double.class, value, 0.0));
      } else if (ATTR_TIMEOUT.equals(tag)) {
         method.setTimeout(convert(Double.class, value, 0.0));
      } else {
         throw new RuntimeException(String.format("Unknown tag(%s) of %s under %s!", tag, method, tags));
      }
   }


   protected java.util.Date toDate(String str, String format) {
      try {
         return new java.text.SimpleDateFormat(format).parse(str);
      } catch (java.text.ParseException e) {
         log.warn("Unable to parse the date.", e);
         throw new RuntimeException(String.format("Unable to parse date(%s) in format(%s)!", str, format), e);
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
