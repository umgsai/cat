package com.dianping.cat.consumer.transaction.model.transform;

import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_DOMAIN;
import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_DOMAIN_NAMES;
import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_FAILMESSAGEURL;
import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_IP;
import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_IPS;
import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_LONGESTMESSAGEURL;
import static com.dianping.cat.consumer.transaction.model.Constants.ELEMENT_SUCCESSMESSAGEURL;

import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_DURATION;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_GRAPH;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_GRAPH_TREND;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_GRAPH2;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_MACHINE;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_NAME;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_RANGE;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_RANGE2;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_STATUSCODE;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_TRANSACTION_REPORT;
import static com.dianping.cat.consumer.transaction.model.Constants.ENTITY_TYPE;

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

import com.dianping.cat.consumer.transaction.model.IEntity;
import com.dianping.cat.consumer.transaction.model.entity.AllDuration;
import com.dianping.cat.consumer.transaction.model.entity.Duration;
import com.dianping.cat.consumer.transaction.model.entity.Graph;
import com.dianping.cat.consumer.transaction.model.entity.Graph2;
import com.dianping.cat.consumer.transaction.model.entity.GraphTrend;
import com.dianping.cat.consumer.transaction.model.entity.Machine;
import com.dianping.cat.consumer.transaction.model.entity.Range;
import com.dianping.cat.consumer.transaction.model.entity.Range2;
import com.dianping.cat.consumer.transaction.model.entity.StatusCode;
import com.dianping.cat.consumer.transaction.model.entity.TransactionName;
import com.dianping.cat.consumer.transaction.model.entity.TransactionReport;
import com.dianping.cat.consumer.transaction.model.entity.TransactionType;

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

   public static TransactionReport parse(InputStream in) throws SAXException, IOException {
      return parseEntity(TransactionReport.class, new InputSource(removeBOM(in)));
   }

   public static TransactionReport parse(Reader reader) throws SAXException, IOException {
      return parseEntity(TransactionReport.class, new InputSource(removeBOM(reader)));
   }

   public static TransactionReport parse(String xml) throws SAXException, IOException {
      return parseEntity(TransactionReport.class, new InputSource(new StringReader(removeBOM(xml))));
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

         if (currentObj instanceof TransactionReport) {
            TransactionReport transactionReport = (TransactionReport) currentObj;

            if (ELEMENT_DOMAIN.equals(currentTag)) {
               transactionReport.addDomain(getText());
            } else if (ELEMENT_IP.equals(currentTag)) {
               transactionReport.addIp(getText());
            }
         } else if (currentObj instanceof TransactionType) {
            TransactionType type = (TransactionType) currentObj;

            if (ELEMENT_SUCCESSMESSAGEURL.equals(currentTag)) {
               type.setSuccessMessageUrl(getText());
            } else if (ELEMENT_FAILMESSAGEURL.equals(currentTag)) {
               type.setFailMessageUrl(getText());
            } else if (ELEMENT_LONGESTMESSAGEURL.equals(currentTag)) {
               type.setLongestMessageUrl(getText());
            }
         } else if (currentObj instanceof TransactionName) {
            TransactionName name = (TransactionName) currentObj;

            if (ELEMENT_SUCCESSMESSAGEURL.equals(currentTag)) {
               name.setSuccessMessageUrl(getText());
            } else if (ELEMENT_FAILMESSAGEURL.equals(currentTag)) {
               name.setFailMessageUrl(getText());
            } else if (ELEMENT_LONGESTMESSAGEURL.equals(currentTag)) {
               name.setLongestMessageUrl(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForAllDuration(AllDuration parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForDuration(Duration parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForGraph(Graph parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForGraph2(Graph2 parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForGraphTrend(GraphTrend parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForMachine(Machine parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_TYPE.equals(qName)) {
         TransactionType type = maker.buildType(attributes);

         linker.onType(parentObj, type);
         objs.push(type);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under machine!", qName));
      }

      tags.push(qName);
   }

   private void parseForName(TransactionName parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_SUCCESSMESSAGEURL.equals(qName) || ELEMENT_FAILMESSAGEURL.equals(qName) || ELEMENT_LONGESTMESSAGEURL.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_RANGE.equals(qName)) {
         Range range = maker.buildRange(attributes);

         linker.onRange(parentObj, range);
         objs.push(range);
      } else if (ENTITY_DURATION.equals(qName)) {
         Duration duration = maker.buildDuration(attributes);

         linker.onDuration(parentObj, duration);
         objs.push(duration);
      } else if (ENTITY_GRAPH.equals(qName)) {
         Graph graph = maker.buildGraph(attributes);

         linker.onGraph(parentObj, graph);
         objs.push(graph);
      } else if (ENTITY_GRAPH_TREND.equals(qName)) {
         GraphTrend graphTrend = maker.buildGraphTrend(attributes);

         linker.onGraphTrend(parentObj, graphTrend);
         objs.push(graphTrend);
      } else if (ENTITY_STATUSCODE.equals(qName)) {
         StatusCode statusCode = maker.buildStatusCode(attributes);

         linker.onStatusCode(parentObj, statusCode);
         objs.push(statusCode);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under name!", qName));
      }

      tags.push(qName);
   }

   private void parseForRange(Range parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForRange2(Range2 parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForStatusCode(StatusCode parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForTransactionReport(TransactionReport parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_DOMAIN_NAMES.equals(qName) || ELEMENT_DOMAIN.equals(qName) || ELEMENT_IPS.equals(qName) || ELEMENT_IP.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_MACHINE.equals(qName)) {
         Machine machine = maker.buildMachine(attributes);

         linker.onMachine(parentObj, machine);
         objs.push(machine);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under transaction-report!", qName));
      }

      tags.push(qName);
   }

   private void parseForType(TransactionType parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_SUCCESSMESSAGEURL.equals(qName) || ELEMENT_FAILMESSAGEURL.equals(qName) || ELEMENT_LONGESTMESSAGEURL.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_NAME.equals(qName)) {
         TransactionName name = maker.buildName(attributes);

         linker.onName(parentObj, name);
         objs.push(name);
      } else if (ENTITY_GRAPH2.equals(qName)) {
         Graph2 graph2 = maker.buildGraph2(attributes);

         linker.onGraph2(parentObj, graph2);
         objs.push(graph2);
      } else if (ENTITY_GRAPH_TREND.equals(qName)) {
         GraphTrend graphTrend = maker.buildGraphTrend(attributes);

         linker.onGraphTrend(parentObj, graphTrend);
         objs.push(graphTrend);
      } else if (ENTITY_RANGE2.equals(qName)) {
         Range2 range2 = maker.buildRange2(attributes);

         linker.onRange2(parentObj, range2);
         objs.push(range2);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under type!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_TRANSACTION_REPORT.equals(qName)) {
         TransactionReport transactionReport = maker.buildTransactionReport(attributes);

         entity = transactionReport;
         objs.push(transactionReport);
         tags.push(qName);
      } else if (ENTITY_MACHINE.equals(qName)) {
         Machine machine = maker.buildMachine(attributes);

         entity = machine;
         objs.push(machine);
         tags.push(qName);
      } else if (ENTITY_TYPE.equals(qName)) {
         TransactionType type = maker.buildType(attributes);

         entity = type;
         objs.push(type);
         tags.push(qName);
      } else if (ENTITY_NAME.equals(qName)) {
         TransactionName name = maker.buildName(attributes);

         entity = name;
         objs.push(name);
         tags.push(qName);
      } else if (ENTITY_RANGE.equals(qName)) {
         Range range = maker.buildRange(attributes);

         entity = range;
         objs.push(range);
         tags.push(qName);
      } else if (ENTITY_DURATION.equals(qName)) {
         Duration duration = maker.buildDuration(attributes);

         entity = duration;
         objs.push(duration);
         tags.push(qName);
      } else if (ENTITY_RANGE2.equals(qName)) {
         Range2 range2 = maker.buildRange2(attributes);

         entity = range2;
         objs.push(range2);
         tags.push(qName);
      } else if (ENTITY_GRAPH.equals(qName)) {
         Graph graph = maker.buildGraph(attributes);

         entity = graph;
         objs.push(graph);
         tags.push(qName);
      } else if (ENTITY_GRAPH2.equals(qName)) {
         Graph2 graph2 = maker.buildGraph2(attributes);

         entity = graph2;
         objs.push(graph2);
         tags.push(qName);
      } else if (ENTITY_GRAPH_TREND.equals(qName)) {
         GraphTrend graphTrend = maker.buildGraphTrend(attributes);

         entity = graphTrend;
         objs.push(graphTrend);
         tags.push(qName);
      } else if (ENTITY_STATUSCODE.equals(qName)) {
         StatusCode statusCode = maker.buildStatusCode(attributes);

         entity = statusCode;
         objs.push(statusCode);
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

            if (parent instanceof TransactionReport) {
               parseForTransactionReport((TransactionReport) parent, tag, qName, attributes);
            } else if (parent instanceof Machine) {
               parseForMachine((Machine) parent, tag, qName, attributes);
            } else if (parent instanceof TransactionType) {
               parseForType((TransactionType) parent, tag, qName, attributes);
            } else if (parent instanceof TransactionName) {
               parseForName((TransactionName) parent, tag, qName, attributes);
            } else if (parent instanceof Range) {
               parseForRange((Range) parent, tag, qName, attributes);
            } else if (parent instanceof Duration) {
               parseForDuration((Duration) parent, tag, qName, attributes);
            } else if (parent instanceof Range2) {
               parseForRange2((Range2) parent, tag, qName, attributes);
            } else if (parent instanceof Graph) {
               parseForGraph((Graph) parent, tag, qName, attributes);
            } else if (parent instanceof Graph2) {
               parseForGraph2((Graph2) parent, tag, qName, attributes);
            } else if (parent instanceof GraphTrend) {
               parseForGraphTrend((GraphTrend) parent, tag, qName, attributes);
            } else if (parent instanceof AllDuration) {
               parseForAllDuration((AllDuration) parent, tag, qName, attributes);
            } else if (parent instanceof StatusCode) {
               parseForStatusCode((StatusCode) parent, tag, qName, attributes);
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
