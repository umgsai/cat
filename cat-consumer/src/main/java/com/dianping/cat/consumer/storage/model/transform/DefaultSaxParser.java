package com.dianping.cat.consumer.storage.model.transform;

import static com.dianping.cat.consumer.storage.model.Constants.ELEMENT_ID;
import static com.dianping.cat.consumer.storage.model.Constants.ELEMENT_IDS;
import static com.dianping.cat.consumer.storage.model.Constants.ELEMENT_IP;
import static com.dianping.cat.consumer.storage.model.Constants.ELEMENT_IPS;
import static com.dianping.cat.consumer.storage.model.Constants.ELEMENT_OP;
import static com.dianping.cat.consumer.storage.model.Constants.ELEMENT_OPS;

import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_DOMAIN;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_MACHINE;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_OPERATION;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_SEGMENT;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_SQL;
import static com.dianping.cat.consumer.storage.model.Constants.ENTITY_STORAGE_REPORT;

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

import com.dianping.cat.consumer.storage.model.IEntity;
import com.dianping.cat.consumer.storage.model.entity.Domain;
import com.dianping.cat.consumer.storage.model.entity.Machine;
import com.dianping.cat.consumer.storage.model.entity.Operation;
import com.dianping.cat.consumer.storage.model.entity.Segment;
import com.dianping.cat.consumer.storage.model.entity.Sql;
import com.dianping.cat.consumer.storage.model.entity.StorageReport;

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

   public static StorageReport parse(InputStream in) throws SAXException, IOException {
      return parseEntity(StorageReport.class, new InputSource(removeBOM(in)));
   }

   public static StorageReport parse(Reader reader) throws SAXException, IOException {
      return parseEntity(StorageReport.class, new InputSource(removeBOM(reader)));
   }

   public static StorageReport parse(String xml) throws SAXException, IOException {
      return parseEntity(StorageReport.class, new InputSource(new StringReader(removeBOM(xml))));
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

         if (currentObj instanceof StorageReport) {
            StorageReport storageReport = (StorageReport) currentObj;

            if (ELEMENT_ID.equals(currentTag)) {
               storageReport.addId(getText());
            } else if (ELEMENT_IP.equals(currentTag)) {
               storageReport.addIp(getText());
            } else if (ELEMENT_OP.equals(currentTag)) {
               storageReport.addOp(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForDomain(Domain parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_OPERATION.equals(qName)) {
         Operation operation = maker.buildOperation(attributes);

         linker.onOperation(parentObj, operation);
         objs.push(operation);
      } else if (ENTITY_SQL.equals(qName)) {
         Sql sql = maker.buildSql(attributes);

         linker.onSql(parentObj, sql);
         objs.push(sql);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under domain!", qName));
      }

      tags.push(qName);
   }

   private void parseForMachine(Machine parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_DOMAIN.equals(qName)) {
         Domain domain = maker.buildDomain(attributes);

         linker.onDomain(parentObj, domain);
         objs.push(domain);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under machine!", qName));
      }

      tags.push(qName);
   }

   private void parseForOperation(Operation parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_SEGMENT.equals(qName)) {
         Segment segment = maker.buildSegment(attributes);

         linker.onSegment(parentObj, segment);
         objs.push(segment);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under operation!", qName));
      }

      tags.push(qName);
   }

   private void parseForSegment(Segment parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForSql(Sql parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForStorageReport(StorageReport parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_IDS.equals(qName) || ELEMENT_ID.equals(qName) || ELEMENT_IPS.equals(qName) || ELEMENT_IP.equals(qName) || ELEMENT_OPS.equals(qName) || ELEMENT_OP.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_MACHINE.equals(qName)) {
         Machine machine = maker.buildMachine(attributes);

         linker.onMachine(parentObj, machine);
         objs.push(machine);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under storage-report!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_STORAGE_REPORT.equals(qName)) {
         StorageReport storageReport = maker.buildStorageReport(attributes);

         entity = storageReport;
         objs.push(storageReport);
         tags.push(qName);
      } else if (ENTITY_MACHINE.equals(qName)) {
         Machine machine = maker.buildMachine(attributes);

         entity = machine;
         objs.push(machine);
         tags.push(qName);
      } else if (ENTITY_DOMAIN.equals(qName)) {
         Domain domain = maker.buildDomain(attributes);

         entity = domain;
         objs.push(domain);
         tags.push(qName);
      } else if (ENTITY_OPERATION.equals(qName)) {
         Operation operation = maker.buildOperation(attributes);

         entity = operation;
         objs.push(operation);
         tags.push(qName);
      } else if (ENTITY_SEGMENT.equals(qName)) {
         Segment segment = maker.buildSegment(attributes);

         entity = segment;
         objs.push(segment);
         tags.push(qName);
      } else if (ENTITY_SQL.equals(qName)) {
         Sql sql = maker.buildSql(attributes);

         entity = sql;
         objs.push(sql);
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

            if (parent instanceof StorageReport) {
               parseForStorageReport((StorageReport) parent, tag, qName, attributes);
            } else if (parent instanceof Machine) {
               parseForMachine((Machine) parent, tag, qName, attributes);
            } else if (parent instanceof Domain) {
               parseForDomain((Domain) parent, tag, qName, attributes);
            } else if (parent instanceof Operation) {
               parseForOperation((Operation) parent, tag, qName, attributes);
            } else if (parent instanceof Segment) {
               parseForSegment((Segment) parent, tag, qName, attributes);
            } else if (parent instanceof Sql) {
               parseForSql((Sql) parent, tag, qName, attributes);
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
