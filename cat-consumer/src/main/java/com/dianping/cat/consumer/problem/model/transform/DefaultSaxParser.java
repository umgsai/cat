package com.dianping.cat.consumer.problem.model.transform;

import static com.dianping.cat.consumer.problem.model.Constants.ELEMENT_DOMAIN;
import static com.dianping.cat.consumer.problem.model.Constants.ELEMENT_DOMAIN_NAMES;
import static com.dianping.cat.consumer.problem.model.Constants.ELEMENT_IP;
import static com.dianping.cat.consumer.problem.model.Constants.ELEMENT_IPS;
import static com.dianping.cat.consumer.problem.model.Constants.ELEMENT_MESSAGE;
import static com.dianping.cat.consumer.problem.model.Constants.ELEMENT_MESSAGES;

import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_DURATION;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_ENTITY;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_ENTRY;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_GRAPH_TREND;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_MACHINE;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_PROBLEM_REPORT;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_SEGMENT;
import static com.dianping.cat.consumer.problem.model.Constants.ENTITY_THREAD;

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

import com.dianping.cat.consumer.problem.model.IEntity;
import com.dianping.cat.consumer.problem.model.entity.Duration;
import com.dianping.cat.consumer.problem.model.entity.Entity;
import com.dianping.cat.consumer.problem.model.entity.Entry;
import com.dianping.cat.consumer.problem.model.entity.GraphTrend;
import com.dianping.cat.consumer.problem.model.entity.JavaThread;
import com.dianping.cat.consumer.problem.model.entity.Machine;
import com.dianping.cat.consumer.problem.model.entity.ProblemReport;
import com.dianping.cat.consumer.problem.model.entity.Segment;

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

   public static ProblemReport parse(InputStream in) throws SAXException, IOException {
      return parseEntity(ProblemReport.class, new InputSource(removeBOM(in)));
   }

   public static ProblemReport parse(Reader reader) throws SAXException, IOException {
      return parseEntity(ProblemReport.class, new InputSource(removeBOM(reader)));
   }

   public static ProblemReport parse(String xml) throws SAXException, IOException {
      return parseEntity(ProblemReport.class, new InputSource(new StringReader(removeBOM(xml))));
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

         if (currentObj instanceof ProblemReport) {
            ProblemReport problemReport = (ProblemReport) currentObj;

            if (ELEMENT_DOMAIN.equals(currentTag)) {
               problemReport.addDomain(getText());
            } else if (ELEMENT_IP.equals(currentTag)) {
               problemReport.addIp(getText());
            }
         } else if (currentObj instanceof Segment) {
            Segment segment = (Segment) currentObj;

            if (ELEMENT_MESSAGE.equals(currentTag)) {
               segment.addMessage(getText());
            }
         } else if (currentObj instanceof Duration) {
            Duration duration = (Duration) currentObj;

            if (ELEMENT_MESSAGE.equals(currentTag)) {
               duration.addMessage(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForDuration(Duration parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_MESSAGES.equals(qName) || ELEMENT_MESSAGE.equals(qName)) {
         objs.push(parentObj);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under duration!", qName));
      }

      tags.push(qName);
   }

   private void parseForEntity(Entity parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_THREAD.equals(qName)) {
         JavaThread thread = maker.buildThread(attributes);

         linker.onThread(parentObj, thread);
         objs.push(thread);
      } else if (ENTITY_DURATION.equals(qName)) {
         Duration duration = maker.buildDuration(attributes);

         linker.onDuration(parentObj, duration);
         objs.push(duration);
      } else if (ENTITY_GRAPH_TREND.equals(qName)) {
         GraphTrend graphTrend = maker.buildGraphTrend(attributes);

         linker.onGraphTrend(parentObj, graphTrend);
         objs.push(graphTrend);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under entity!", qName));
      }

      tags.push(qName);
   }

   private void parseForEntry(Entry parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_DURATION.equals(qName)) {
         Duration duration = maker.buildDuration(attributes);

         linker.onDuration(parentObj, duration);
         objs.push(duration);
      } else if (ENTITY_THREAD.equals(qName)) {
         JavaThread thread = maker.buildThread(attributes);

         linker.onThread(parentObj, thread);
         objs.push(thread);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under entry!", qName));
      }

      tags.push(qName);
   }

   private void parseForGraphTrend(GraphTrend parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForMachine(Machine parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_ENTRY.equals(qName)) {
         Entry entry = maker.buildEntry(attributes);

         linker.onEntry(parentObj, entry);
         objs.push(entry);
      } else if (ENTITY_ENTITY.equals(qName)) {
         Entity entity = maker.buildEntity(attributes);

         linker.onEntity(parentObj, entity);
         objs.push(entity);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under machine!", qName));
      }

      tags.push(qName);
   }

   private void parseForProblemReport(ProblemReport parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_DOMAIN_NAMES.equals(qName) || ELEMENT_DOMAIN.equals(qName) || ELEMENT_IPS.equals(qName) || ELEMENT_IP.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_MACHINE.equals(qName)) {
         Machine machine = maker.buildMachine(attributes);

         linker.onMachine(parentObj, machine);
         objs.push(machine);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under problem-report!", qName));
      }

      tags.push(qName);
   }

   private void parseForSegment(Segment parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_MESSAGES.equals(qName) || ELEMENT_MESSAGE.equals(qName)) {
         objs.push(parentObj);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under segment!", qName));
      }

      tags.push(qName);
   }

   private void parseForThread(JavaThread parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_SEGMENT.equals(qName)) {
         Segment segment = maker.buildSegment(attributes);

         linker.onSegment(parentObj, segment);
         objs.push(segment);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under thread!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_PROBLEM_REPORT.equals(qName)) {
         ProblemReport problemReport = maker.buildProblemReport(attributes);

         this.entity = problemReport;
         objs.push(problemReport);
         tags.push(qName);
      } else if (ENTITY_MACHINE.equals(qName)) {
         Machine machine = maker.buildMachine(attributes);

         this.entity = machine;
         objs.push(machine);
         tags.push(qName);
      } else if (ENTITY_ENTRY.equals(qName)) {
         Entry entry = maker.buildEntry(attributes);

         this.entity = entry;
         objs.push(entry);
         tags.push(qName);
      } else if (ENTITY_THREAD.equals(qName)) {
         JavaThread thread = maker.buildThread(attributes);

         this.entity = thread;
         objs.push(thread);
         tags.push(qName);
      } else if (ENTITY_SEGMENT.equals(qName)) {
         Segment segment = maker.buildSegment(attributes);

         this.entity = segment;
         objs.push(segment);
         tags.push(qName);
      } else if (ENTITY_DURATION.equals(qName)) {
         Duration duration = maker.buildDuration(attributes);

         this.entity = duration;
         objs.push(duration);
         tags.push(qName);
      } else if (ENTITY_ENTITY.equals(qName)) {
         Entity entity = maker.buildEntity(attributes);

         this.entity = entity;
         objs.push(entity);
         tags.push(qName);
      } else if (ENTITY_GRAPH_TREND.equals(qName)) {
         GraphTrend graphTrend = maker.buildGraphTrend(attributes);

         this.entity = graphTrend;
         objs.push(graphTrend);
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

            if (parent instanceof ProblemReport) {
               parseForProblemReport((ProblemReport) parent, tag, qName, attributes);
            } else if (parent instanceof Machine) {
               parseForMachine((Machine) parent, tag, qName, attributes);
            } else if (parent instanceof Entry) {
               parseForEntry((Entry) parent, tag, qName, attributes);
            } else if (parent instanceof JavaThread) {
               parseForThread((JavaThread) parent, tag, qName, attributes);
            } else if (parent instanceof Segment) {
               parseForSegment((Segment) parent, tag, qName, attributes);
            } else if (parent instanceof Duration) {
               parseForDuration((Duration) parent, tag, qName, attributes);
            } else if (parent instanceof Entity) {
               parseForEntity((Entity) parent, tag, qName, attributes);
            } else if (parent instanceof GraphTrend) {
               parseForGraphTrend((GraphTrend) parent, tag, qName, attributes);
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
