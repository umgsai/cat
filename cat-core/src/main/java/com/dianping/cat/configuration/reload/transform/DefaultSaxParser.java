package com.dianping.cat.configuration.reload.transform;

import static com.dianping.cat.configuration.reload.Constants.ENTITY_REPORT_PERIOD;
import static com.dianping.cat.configuration.reload.Constants.ENTITY_REPORT_RELOAD_CONFIG;
import static com.dianping.cat.configuration.reload.Constants.ENTITY_REPORT_TYPE;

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

import com.dianping.cat.configuration.reload.IEntity;
import com.dianping.cat.configuration.reload.entity.ReportPeriod;
import com.dianping.cat.configuration.reload.entity.ReportReloadConfig;
import com.dianping.cat.configuration.reload.entity.ReportType;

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

   public static ReportReloadConfig parse(InputStream in) throws SAXException, IOException {
      return parseEntity(ReportReloadConfig.class, new InputSource(removeBOM(in)));
   }

   public static ReportReloadConfig parse(Reader reader) throws SAXException, IOException {
      return parseEntity(ReportReloadConfig.class, new InputSource(removeBOM(reader)));
   }

   public static ReportReloadConfig parse(String xml) throws SAXException, IOException {
      return parseEntity(ReportReloadConfig.class, new InputSource(new StringReader(removeBOM(xml))));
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

   private void parseForReportPeriod(ReportPeriod parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForReportReloadConfig(ReportReloadConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_REPORT_TYPE.equals(qName)) {
         ReportType reportType = maker.buildReportType(attributes);

         linker.onReportType(parentObj, reportType);
         objs.push(reportType);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under report-reload-config!", qName));
      }

      tags.push(qName);
   }

   private void parseForReportType(ReportType parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_REPORT_PERIOD.equals(qName)) {
         ReportPeriod reportPeriod = maker.buildReportPeriod(attributes);

         linker.onReportPeriod(parentObj, reportPeriod);
         objs.push(reportPeriod);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under report-type!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_REPORT_RELOAD_CONFIG.equals(qName)) {
         ReportReloadConfig reportReloadConfig = maker.buildReportReloadConfig(attributes);

         entity = reportReloadConfig;
         objs.push(reportReloadConfig);
         tags.push(qName);
      } else if (ENTITY_REPORT_TYPE.equals(qName)) {
         ReportType reportType = maker.buildReportType(attributes);

         entity = reportType;
         objs.push(reportType);
         tags.push(qName);
      } else if (ENTITY_REPORT_PERIOD.equals(qName)) {
         ReportPeriod reportPeriod = maker.buildReportPeriod(attributes);

         entity = reportPeriod;
         objs.push(reportPeriod);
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

            if (parent instanceof ReportReloadConfig) {
               parseForReportReloadConfig((ReportReloadConfig) parent, tag, qName, attributes);
            } else if (parent instanceof ReportType) {
               parseForReportType((ReportType) parent, tag, qName, attributes);
            } else if (parent instanceof ReportPeriod) {
               parseForReportPeriod((ReportPeriod) parent, tag, qName, attributes);
            } else {
               throw new RuntimeException(String.format("Unknown entity(%s) under %s!", qName, parent.getClass().getName()));
            }
         }

         text.setLength(0);
        } else {
         throw new SAXException(String.format("Namespace(%s) is not supported by %s.", uri, this.getClass().getName()));
      }
   }
}
