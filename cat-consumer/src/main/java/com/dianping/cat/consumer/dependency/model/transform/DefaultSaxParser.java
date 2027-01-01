package com.dianping.cat.consumer.dependency.model.transform;

import static com.dianping.cat.consumer.dependency.model.Constants.ELEMENT_DOMAINNAME;
import static com.dianping.cat.consumer.dependency.model.Constants.ELEMENT_DOMAIN_NAMES;

import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_DEPENDENCY;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_DEPENDENCY_REPORT;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_INDEX;
import static com.dianping.cat.consumer.dependency.model.Constants.ENTITY_SEGMENT;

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

import com.dianping.cat.consumer.dependency.model.IEntity;
import com.dianping.cat.consumer.dependency.model.entity.Dependency;
import com.dianping.cat.consumer.dependency.model.entity.DependencyReport;
import com.dianping.cat.consumer.dependency.model.entity.Index;
import com.dianping.cat.consumer.dependency.model.entity.Segment;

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

   public static DependencyReport parse(InputStream in) throws SAXException, IOException {
      return parseEntity(DependencyReport.class, new InputSource(removeBOM(in)));
   }

   public static DependencyReport parse(Reader reader) throws SAXException, IOException {
      return parseEntity(DependencyReport.class, new InputSource(removeBOM(reader)));
   }

   public static DependencyReport parse(String xml) throws SAXException, IOException {
      return parseEntity(DependencyReport.class, new InputSource(new StringReader(removeBOM(xml))));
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
         Object currentObj = objs.pop();
         String currentTag = tags.pop();

         if (currentObj instanceof DependencyReport) {
            DependencyReport dependencyReport = (DependencyReport) currentObj;

            if (ELEMENT_DOMAINNAME.equals(currentTag)) {
               dependencyReport.addDomainName(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForDependency(Dependency parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForDependencyReport(DependencyReport parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_DOMAIN_NAMES.equals(qName) || ELEMENT_DOMAINNAME.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_SEGMENT.equals(qName)) {
         Segment segment = maker.buildSegment(attributes);

         linker.onSegment(parentObj, segment);
         objs.push(segment);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under dependency-report!", qName));
      }

      tags.push(qName);
   }

   private void parseForIndex(Index parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForSegment(Segment parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_INDEX.equals(qName)) {
         Index index = maker.buildIndex(attributes);

         linker.onIndex(parentObj, index);
         objs.push(index);
      } else if (ENTITY_DEPENDENCY.equals(qName)) {
         Dependency dependency = maker.buildDependency(attributes);

         linker.onDependency(parentObj, dependency);
         objs.push(dependency);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under segment!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_DEPENDENCY_REPORT.equals(qName)) {
         DependencyReport dependencyReport = maker.buildDependencyReport(attributes);

         entity = dependencyReport;
         objs.push(dependencyReport);
         tags.push(qName);
      } else if (ENTITY_SEGMENT.equals(qName)) {
         Segment segment = maker.buildSegment(attributes);

         entity = segment;
         objs.push(segment);
         tags.push(qName);
      } else if (ENTITY_INDEX.equals(qName)) {
         Index index = maker.buildIndex(attributes);

         entity = index;
         objs.push(index);
         tags.push(qName);
      } else if (ENTITY_DEPENDENCY.equals(qName)) {
         Dependency dependency = maker.buildDependency(attributes);

         entity = dependency;
         objs.push(dependency);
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

            if (parent instanceof DependencyReport) {
               parseForDependencyReport((DependencyReport) parent, tag, qName, attributes);
            } else if (parent instanceof Segment) {
               parseForSegment((Segment) parent, tag, qName, attributes);
            } else if (parent instanceof Index) {
               parseForIndex((Index) parent, tag, qName, attributes);
            } else if (parent instanceof Dependency) {
               parseForDependency((Dependency) parent, tag, qName, attributes);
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

   protected Number toNumber(String str, String format) {
      try {
         return new java.text.DecimalFormat(format).parse(str);
      } catch (java.text.ParseException e) {
         log.warn("Unable to parse the number.", e);
         throw new RuntimeException(String.format("Unable to parse number(%s) in format(%s)!", str, format), e);
      }
   }
}
