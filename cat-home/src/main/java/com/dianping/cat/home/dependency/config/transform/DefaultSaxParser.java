package com.dianping.cat.home.dependency.config.transform;

import static com.dianping.cat.home.dependency.config.Constants.ENTITY_DOMAIN_CONFIG;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_EDGE_CONFIG;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_NODE_CONFIG;
import static com.dianping.cat.home.dependency.config.Constants.ENTITY_TOPOLOGY_GRAPH_CONFIG;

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

import com.dianping.cat.home.dependency.config.IEntity;
import com.dianping.cat.home.dependency.config.entity.DomainConfig;
import com.dianping.cat.home.dependency.config.entity.EdgeConfig;
import com.dianping.cat.home.dependency.config.entity.NodeConfig;
import com.dianping.cat.home.dependency.config.entity.TopologyGraphConfig;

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

   public static TopologyGraphConfig parse(InputStream in) throws SAXException, IOException {
      return parseEntity(TopologyGraphConfig.class, new InputSource(removeBOM(in)));
   }

   public static TopologyGraphConfig parse(Reader reader) throws SAXException, IOException {
      return parseEntity(TopologyGraphConfig.class, new InputSource(removeBOM(reader)));
   }

   public static TopologyGraphConfig parse(String xml) throws SAXException, IOException {
      return parseEntity(TopologyGraphConfig.class, new InputSource(new StringReader(removeBOM(xml))));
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

   private void parseForDomainConfig(DomainConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForEdgeConfig(EdgeConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForNodeConfig(NodeConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_DOMAIN_CONFIG.equals(qName)) {
         DomainConfig domainConfig = maker.buildDomainConfig(attributes);

         linker.onDomainConfig(parentObj, domainConfig);
         objs.push(domainConfig);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under node-config!", qName));
      }

      tags.push(qName);
   }

   private void parseForTopologyGraphConfig(TopologyGraphConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_NODE_CONFIG.equals(qName)) {
         NodeConfig nodeConfig = maker.buildNodeConfig(attributes);

         linker.onNodeConfig(parentObj, nodeConfig);
         objs.push(nodeConfig);
      } else if (ENTITY_EDGE_CONFIG.equals(qName)) {
         EdgeConfig edgeConfig = maker.buildEdgeConfig(attributes);

         linker.onEdgeConfig(parentObj, edgeConfig);
         objs.push(edgeConfig);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under topology-graph-config!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_TOPOLOGY_GRAPH_CONFIG.equals(qName)) {
         TopologyGraphConfig topologyGraphConfig = maker.buildTopologyGraphConfig(attributes);

         entity = topologyGraphConfig;
         objs.push(topologyGraphConfig);
         tags.push(qName);
      } else if (ENTITY_NODE_CONFIG.equals(qName)) {
         NodeConfig nodeConfig = maker.buildNodeConfig(attributes);

         entity = nodeConfig;
         objs.push(nodeConfig);
         tags.push(qName);
      } else if (ENTITY_DOMAIN_CONFIG.equals(qName)) {
         DomainConfig domainConfig = maker.buildDomainConfig(attributes);

         entity = domainConfig;
         objs.push(domainConfig);
         tags.push(qName);
      } else if (ENTITY_EDGE_CONFIG.equals(qName)) {
         EdgeConfig edgeConfig = maker.buildEdgeConfig(attributes);

         entity = edgeConfig;
         objs.push(edgeConfig);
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

            if (parent instanceof TopologyGraphConfig) {
               parseForTopologyGraphConfig((TopologyGraphConfig) parent, tag, qName, attributes);
            } else if (parent instanceof NodeConfig) {
               parseForNodeConfig((NodeConfig) parent, tag, qName, attributes);
            } else if (parent instanceof DomainConfig) {
               parseForDomainConfig((DomainConfig) parent, tag, qName, attributes);
            } else if (parent instanceof EdgeConfig) {
               parseForEdgeConfig((EdgeConfig) parent, tag, qName, attributes);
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
