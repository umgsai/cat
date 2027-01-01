package com.dianping.cat.configuration.server.transform;

import static com.dianping.cat.configuration.server.Constants.ENTITY_CONSUMER;
import static com.dianping.cat.configuration.server.Constants.ENTITY_DOMAIN;
import static com.dianping.cat.configuration.server.Constants.ENTITY_HARFS;
import static com.dianping.cat.configuration.server.Constants.ENTITY_HDFS;
import static com.dianping.cat.configuration.server.Constants.ENTITY_LONG_CONFIG;
import static com.dianping.cat.configuration.server.Constants.ENTITY_PROPERTY;
import static com.dianping.cat.configuration.server.Constants.ENTITY_SERVER;
import static com.dianping.cat.configuration.server.Constants.ENTITY_SERVER_CONFIG;
import static com.dianping.cat.configuration.server.Constants.ENTITY_STORAGE;
import static com.dianping.cat.configuration.server.Constants.ENTITY_PROPERTIES;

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

import com.dianping.cat.configuration.server.IEntity;
import com.dianping.cat.configuration.server.entity.ConsumerConfig;
import com.dianping.cat.configuration.server.entity.Domain;
import com.dianping.cat.configuration.server.entity.HarfsConfig;
import com.dianping.cat.configuration.server.entity.HdfsConfig;
import com.dianping.cat.configuration.server.entity.LongConfig;
import com.dianping.cat.configuration.server.entity.Property;
import com.dianping.cat.configuration.server.entity.Server;
import com.dianping.cat.configuration.server.entity.ServerConfig;
import com.dianping.cat.configuration.server.entity.StorageConfig;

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

   public static ServerConfig parse(InputStream in) throws SAXException, IOException {
      return parseEntity(ServerConfig.class, new InputSource(removeBOM(in)));
   }

   public static ServerConfig parse(Reader reader) throws SAXException, IOException {
      return parseEntity(ServerConfig.class, new InputSource(removeBOM(reader)));
   }

   public static ServerConfig parse(String xml) throws SAXException, IOException {
      return parseEntity(ServerConfig.class, new InputSource(new StringReader(removeBOM(xml))));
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

   private void parseForConsumer(ConsumerConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_LONG_CONFIG.equals(qName)) {
         LongConfig longConfig = maker.buildLongConfig(attributes);

         linker.onLongConfig(parentObj, longConfig);
         objs.push(longConfig);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under consumer!", qName));
      }

      tags.push(qName);
   }

   private void parseForDomain(Domain parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForHarfs(HarfsConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForHdfs(HdfsConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForLongConfig(LongConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_DOMAIN.equals(qName)) {
         Domain domain = maker.buildDomain(attributes);

         linker.onDomain(parentObj, domain);
         objs.push(domain);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under long-config!", qName));
      }

      tags.push(qName);
   }

   private void parseForProperty(Property parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForServer(Server parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_PROPERTIES.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_PROPERTY.equals(qName)) {
         Property property = maker.buildProperty(attributes);

         linker.onProperty(parentObj, property);
         objs.push(property);
      } else if (ENTITY_STORAGE.equals(qName)) {
         StorageConfig storage = maker.buildStorage(attributes);

         linker.onStorage(parentObj, storage);
         objs.push(storage);
      } else if (ENTITY_CONSUMER.equals(qName)) {
         ConsumerConfig consumer = maker.buildConsumer(attributes);

         linker.onConsumer(parentObj, consumer);
         objs.push(consumer);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under server!", qName));
      }

      tags.push(qName);
   }

   private void parseForServerConfig(ServerConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_SERVER.equals(qName)) {
         Server server = maker.buildServer(attributes);

         linker.onServer(parentObj, server);
         objs.push(server);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under server-config!", qName));
      }

      tags.push(qName);
   }

   private void parseForStorage(StorageConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_PROPERTIES.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_HDFS.equals(qName)) {
         HdfsConfig hdfs = maker.buildHdfs(attributes);

         linker.onHdfs(parentObj, hdfs);
         objs.push(hdfs);
      } else if (ENTITY_HARFS.equals(qName)) {
         HarfsConfig harfs = maker.buildHarfs(attributes);

         linker.onHarfs(parentObj, harfs);
         objs.push(harfs);
      } else if (ENTITY_PROPERTY.equals(qName)) {
         Property property = maker.buildProperty(attributes);

         linker.onProperty(parentObj, property);
         objs.push(property);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under storage!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_SERVER_CONFIG.equals(qName)) {
         ServerConfig serverConfig = maker.buildServerConfig(attributes);

         entity = serverConfig;
         objs.push(serverConfig);
         tags.push(qName);
      } else if (ENTITY_SERVER.equals(qName)) {
         Server server = maker.buildServer(attributes);

         entity = server;
         objs.push(server);
         tags.push(qName);
      } else if (ENTITY_PROPERTY.equals(qName)) {
         Property property = maker.buildProperty(attributes);

         entity = property;
         objs.push(property);
         tags.push(qName);
      } else if (ENTITY_STORAGE.equals(qName)) {
         StorageConfig storage = maker.buildStorage(attributes);

         entity = storage;
         objs.push(storage);
         tags.push(qName);
      } else if (ENTITY_HDFS.equals(qName)) {
         HdfsConfig hdfs = maker.buildHdfs(attributes);

         entity = hdfs;
         objs.push(hdfs);
         tags.push(qName);
      } else if (ENTITY_HARFS.equals(qName)) {
         HarfsConfig harfs = maker.buildHarfs(attributes);

         entity = harfs;
         objs.push(harfs);
         tags.push(qName);
      } else if (ENTITY_CONSUMER.equals(qName)) {
         ConsumerConfig consumer = maker.buildConsumer(attributes);

         entity = consumer;
         objs.push(consumer);
         tags.push(qName);
      } else if (ENTITY_LONG_CONFIG.equals(qName)) {
         LongConfig longConfig = maker.buildLongConfig(attributes);

         entity = longConfig;
         objs.push(longConfig);
         tags.push(qName);
      } else if (ENTITY_DOMAIN.equals(qName)) {
         Domain domain = maker.buildDomain(attributes);

         entity = domain;
         objs.push(domain);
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

            if (parent instanceof ServerConfig) {
               parseForServerConfig((ServerConfig) parent, tag, qName, attributes);
            } else if (parent instanceof Server) {
               parseForServer((Server) parent, tag, qName, attributes);
            } else if (parent instanceof Property) {
               parseForProperty((Property) parent, tag, qName, attributes);
            } else if (parent instanceof StorageConfig) {
               parseForStorage((StorageConfig) parent, tag, qName, attributes);
            } else if (parent instanceof HdfsConfig) {
               parseForHdfs((HdfsConfig) parent, tag, qName, attributes);
            } else if (parent instanceof HarfsConfig) {
               parseForHarfs((HarfsConfig) parent, tag, qName, attributes);
            } else if (parent instanceof ConsumerConfig) {
               parseForConsumer((ConsumerConfig) parent, tag, qName, attributes);
            } else if (parent instanceof LongConfig) {
               parseForLongConfig((LongConfig) parent, tag, qName, attributes);
            } else if (parent instanceof Domain) {
               parseForDomain((Domain) parent, tag, qName, attributes);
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
