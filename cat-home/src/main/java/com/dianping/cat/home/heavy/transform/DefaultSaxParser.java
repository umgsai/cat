package com.dianping.cat.home.heavy.transform;

import static com.dianping.cat.home.heavy.Constants.ENTITY_HEAVY_CACHE;
import static com.dianping.cat.home.heavy.Constants.ENTITY_HEAVY_CALL;
import static com.dianping.cat.home.heavy.Constants.ENTITY_HEAVY_REPORT;
import static com.dianping.cat.home.heavy.Constants.ENTITY_HEAVY_SQL;
import static com.dianping.cat.home.heavy.Constants.ENTITY_SERVICE;
import static com.dianping.cat.home.heavy.Constants.ENTITY_URL;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.BufferedReader;
import java.io.Reader;
import java.io.StringReader;
import java.util.Stack;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.apache.commons.lang3.StringUtils;
import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.dianping.cat.home.heavy.IEntity;
import com.dianping.cat.home.heavy.entity.HeavyCache;
import com.dianping.cat.home.heavy.entity.HeavyCall;
import com.dianping.cat.home.heavy.entity.HeavyReport;
import com.dianping.cat.home.heavy.entity.HeavySql;
import com.dianping.cat.home.heavy.entity.Service;
import com.dianping.cat.home.heavy.entity.Url;

import lombok.AccessLevel;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultSaxParser extends DefaultHandler {

   private DefaultLinker linker = new DefaultLinker(true);

   private DefaultSaxMaker maker = new DefaultSaxMaker();

   private Stack<String> tags = new Stack<String>();

   private Stack<Object> objs = new Stack<Object>();

   @Getter(AccessLevel.PRIVATE)
   private IEntity<?> entity;

   private StringBuilder text = new StringBuilder();

   public static HeavyReport parse(InputStream in) throws SAXException, IOException {
      return parseEntity(HeavyReport.class, new InputSource(removeBOM(in)));
   }

   public static HeavyReport parse(Reader reader) throws SAXException, IOException {
      return parseEntity(HeavyReport.class, new InputSource(removeBOM(reader)));
   }

   public static HeavyReport parse(String xml) throws SAXException, IOException {
      return parseEntity(HeavyReport.class, new InputSource(new StringReader(removeBOM(xml))));
   }

   @SuppressWarnings("unchecked")
   private static <T extends IEntity<?>> T parseEntity(Class<T> type, InputSource is) throws SAXException, IOException {
      try {
         DefaultSaxParser handler = new DefaultSaxParser();
         SAXParserFactory factory = SAXParserFactory.newInstance();

         factory.setValidating(false);
         factory.setFeature("http://xml.org/sax/features/validation", false);

         factory.newSAXParser().parse(is, handler);
         return (T) handler.getEntity();
      } catch (ParserConfigurationException e) {
         log.warn("Unable to configure the XML parser.", e);
         throw new IllegalStateException("Unable to get SAX parser instance!", e);
      }
   }

   public static <T extends IEntity<?>> T parseEntity(Class<T> type, InputStream in) throws SAXException, IOException {
      return parseEntity(type, new InputSource(removeBOM(in)));
   }

   public static <T extends IEntity<?>> T parseEntity(Class<T> type, String xml) throws SAXException, IOException {
      return parseEntity(type, new InputSource(new StringReader(removeBOM(xml))));
   }

   // to remove Byte Order Mark(BOM) at the head of windows utf-8 file
   @SuppressWarnings("unchecked")
   private static <T> T removeBOM(T obj) throws IOException {
      if (obj instanceof String) {
         String str = (String) obj;

         if (str.length() != 0 && str.charAt(0) == 0xFEFF) {
            return (T) str.substring(1);
         } else {
            return obj;
         }
      } else if (obj instanceof InputStream) {
         BufferedInputStream in = new BufferedInputStream((InputStream) obj);

         in.mark(3);

         if (in.read() != 0xEF || in.read() != 0xBB || in.read() != 0xBF) {
            in.reset();
         }

         return (T) in;
      } else if (obj instanceof Reader) {
         BufferedReader in = new BufferedReader((Reader) obj);

         in.mark(1);

         if (in.read() != 0xFEFF) {
            in.reset();
         }

         return (T) in;
      } else {
         return obj;
      }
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

   @Override
   public void characters(char[] ch, int start, int length) throws SAXException {
      text.append(ch, start, length);
   }

   @Override
   public void endDocument() throws SAXException {
      linker.finish();
   }

   @Override
   public void endElement(String uri, String localName, String qName) throws SAXException {
      if (StringUtils.isEmpty(uri)) {
         objs.pop();
         tags.pop();

      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForHeavyCache(HeavyCache parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_URL.equals(qName)) {
         Url url = maker.buildUrl(attributes);

         linker.onUrl(parentObj, url);
         objs.push(url);
      } else if (ENTITY_SERVICE.equals(qName)) {
         Service service = maker.buildService(attributes);

         linker.onService(parentObj, service);
         objs.push(service);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under heavy-cache!", qName));
      }

      tags.push(qName);
   }

   private void parseForHeavyCall(HeavyCall parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_URL.equals(qName)) {
         Url url = maker.buildUrl(attributes);

         linker.onUrl(parentObj, url);
         objs.push(url);
      } else if (ENTITY_SERVICE.equals(qName)) {
         Service service = maker.buildService(attributes);

         linker.onService(parentObj, service);
         objs.push(service);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under heavy-call!", qName));
      }

      tags.push(qName);
   }

   private void parseForHeavyReport(HeavyReport parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_HEAVY_SQL.equals(qName)) {
         HeavySql heavySql = maker.buildHeavySql(attributes);

         linker.onHeavySql(parentObj, heavySql);
         objs.push(heavySql);
      } else if (ENTITY_HEAVY_CALL.equals(qName)) {
         HeavyCall heavyCall = maker.buildHeavyCall(attributes);

         linker.onHeavyCall(parentObj, heavyCall);
         objs.push(heavyCall);
      } else if (ENTITY_HEAVY_CACHE.equals(qName)) {
         HeavyCache heavyCache = maker.buildHeavyCache(attributes);

         linker.onHeavyCache(parentObj, heavyCache);
         objs.push(heavyCache);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under heavy-report!", qName));
      }

      tags.push(qName);
   }

   private void parseForHeavySql(HeavySql parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_URL.equals(qName)) {
         Url url = maker.buildUrl(attributes);

         linker.onUrl(parentObj, url);
         objs.push(url);
      } else if (ENTITY_SERVICE.equals(qName)) {
         Service service = maker.buildService(attributes);

         linker.onService(parentObj, service);
         objs.push(service);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under heavy-sql!", qName));
      }

      tags.push(qName);
   }

   private void parseForService(Service parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForUrl(Url parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_HEAVY_REPORT.equals(qName)) {
         HeavyReport heavyReport = maker.buildHeavyReport(attributes);

         entity = heavyReport;
         objs.push(heavyReport);
         tags.push(qName);
      } else if (ENTITY_HEAVY_SQL.equals(qName)) {
         HeavySql heavySql = maker.buildHeavySql(attributes);

         entity = heavySql;
         objs.push(heavySql);
         tags.push(qName);
      } else if (ENTITY_URL.equals(qName)) {
         Url url = maker.buildUrl(attributes);

         entity = url;
         objs.push(url);
         tags.push(qName);
      } else if (ENTITY_SERVICE.equals(qName)) {
         Service service = maker.buildService(attributes);

         entity = service;
         objs.push(service);
         tags.push(qName);
      } else if (ENTITY_HEAVY_CALL.equals(qName)) {
         HeavyCall heavyCall = maker.buildHeavyCall(attributes);

         entity = heavyCall;
         objs.push(heavyCall);
         tags.push(qName);
      } else if (ENTITY_HEAVY_CACHE.equals(qName)) {
         HeavyCache heavyCache = maker.buildHeavyCache(attributes);

         entity = heavyCache;
         objs.push(heavyCache);
         tags.push(qName);
      } else {
         throw new SAXException("Unknown root element(" + qName + ") found!");
      }
   }

   @Override
   public void startElement(String uri, String localName, String qName, Attributes attributes) throws SAXException {
      if (StringUtils.isEmpty(uri)) {
         if (objs.isEmpty()) { // root
            parseRoot(qName, attributes);
         } else {
            Object parent = objs.peek();
            String tag = tags.peek();

            if (parent instanceof HeavyReport) {
               parseForHeavyReport((HeavyReport) parent, tag, qName, attributes);
            } else if (parent instanceof HeavySql) {
               parseForHeavySql((HeavySql) parent, tag, qName, attributes);
            } else if (parent instanceof Url) {
               parseForUrl((Url) parent, tag, qName, attributes);
            } else if (parent instanceof Service) {
               parseForService((Service) parent, tag, qName, attributes);
            } else if (parent instanceof HeavyCall) {
               parseForHeavyCall((HeavyCall) parent, tag, qName, attributes);
            } else if (parent instanceof HeavyCache) {
               parseForHeavyCache((HeavyCache) parent, tag, qName, attributes);
            } else {
               throw new RuntimeException(String.format("Unknown entity(%s) under %s!", qName, parent.getClass().getName()));
            }
         }

         text.setLength(0);
        } else {
         throw new SAXException(String.format("Namespace(%s) is not supported by %s.", uri, this.getClass().getName()));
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
}
