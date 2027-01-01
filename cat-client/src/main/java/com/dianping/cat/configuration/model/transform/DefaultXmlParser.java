package com.dianping.cat.configuration.model.transform;


import static com.dianping.cat.configuration.model.Constants.ENTITY_CONFIG;
import static com.dianping.cat.configuration.model.Constants.ENTITY_DOMAIN;
import static com.dianping.cat.configuration.model.Constants.ENTITY_HOST;
import static com.dianping.cat.configuration.model.Constants.ENTITY_PROPERTY;
import static com.dianping.cat.configuration.model.Constants.ENTITY_SERVER;
import static com.dianping.cat.configuration.model.Constants.ENTITY_PROPERTIES;
import static com.dianping.cat.configuration.model.Constants.ENTITY_SERVERS;

import java.io.IOException;
import java.util.Stack;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.dianping.cat.configuration.model.IEntity;
import com.dianping.cat.configuration.model.entity.ClientConfig;
import com.dianping.cat.configuration.model.entity.Domain;
import com.dianping.cat.configuration.model.entity.Host;
import com.dianping.cat.configuration.model.entity.Property;
import com.dianping.cat.configuration.model.entity.Server;
import com.dianping.cat.support.StringUtils;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultXmlParser extends DefaultHandler {

   private DefaultLinker linker = new DefaultLinker(true);

   private DefaultXmlMaker maker = new DefaultXmlMaker();

   private Stack<String> tags = new Stack<String>();

   private Stack<Object> objs = new Stack<Object>();

   private IEntity<?> root;

   private StringBuilder text = new StringBuilder(256);

   @SuppressWarnings("unchecked")
   public <T extends IEntity<?>> T parse(Class<T> entityType, InputSource input) throws IOException {
      try {
         SAXParserFactory factory = SAXParserFactory.newInstance();

         factory.setValidating(false);
         factory.setFeature("http://xml.org/sax/features/validation", false);
         factory.newSAXParser().parse(input, this);

         linker.finish();

         if (entityType.isAssignableFrom(root.getClass())) {
            return (T) root;
         } else {
            throw new IllegalArgumentException(String.format("Expected %s, but was %s", entityType, root.getClass()));
         }
      } catch (ParserConfigurationException e) {
         log.warn("Unable to configure the XML parser.", e);
         throw new IllegalStateException("Unable to get SAX Parser! " + e, e);
      } catch (SAXException e) {
         log.warn("Unable to parse XML.", e);
         throw new IOException("Unable to parse XML! " + e, e);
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
   public void endElement(String uri, String localName, String qName) throws SAXException {
      if (StringUtils.isEmpty(uri)) {
         Object currentObj = objs.pop();

         tags.pop();

         if (currentObj instanceof Property) {
            Property property = (Property) currentObj;

            property.setValue(getText());
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForConfig(ClientConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_SERVERS.equals(qName) || ENTITY_PROPERTIES.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_HOST.equals(qName)) {
         Host host = maker.buildHost(attributes);

         linker.onHost(parentObj, host);
         objs.push(host);
      } else if (ENTITY_DOMAIN.equals(qName)) {
         Domain domain = maker.buildDomain(attributes);

         linker.onDomain(parentObj, domain);
         objs.push(domain);
      } else if (ENTITY_SERVER.equals(qName)) {
         Server server = maker.buildServer(attributes);

         linker.onServer(parentObj, server);
         objs.push(server);
      } else if (ENTITY_PROPERTY.equals(qName)) {
         Property property = maker.buildProperty(attributes);

         linker.onProperty(parentObj, property);
         objs.push(property);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under config!", qName));
      }

      tags.push(qName);
   }

   private void parseForDomain(Domain parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForHost(Host parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForProperty(Property parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForServer(Server parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_CONFIG.equals(qName)) {
         ClientConfig config = maker.buildConfig(attributes);

         root = config;
         objs.push(config);
         tags.push(qName);
      } else if (ENTITY_HOST.equals(qName)) {
         Host host = maker.buildHost(attributes);

         root = host;
         objs.push(host);
         tags.push(qName);
      } else if (ENTITY_DOMAIN.equals(qName)) {
         Domain domain = maker.buildDomain(attributes);

         root = domain;
         objs.push(domain);
         tags.push(qName);
      } else if (ENTITY_SERVER.equals(qName)) {
         Server server = maker.buildServer(attributes);

         root = server;
         objs.push(server);
         tags.push(qName);
      } else if (ENTITY_PROPERTY.equals(qName)) {
         Property property = maker.buildProperty(attributes);

         root = property;
         objs.push(property);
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

            if (parent instanceof ClientConfig) {
               parseForConfig((ClientConfig) parent, tag, qName, attributes);
            } else if (parent instanceof Host) {
               parseForHost((Host) parent, tag, qName, attributes);
            } else if (parent instanceof Domain) {
               parseForDomain((Domain) parent, tag, qName, attributes);
            } else if (parent instanceof Server) {
               parseForServer((Server) parent, tag, qName, attributes);
            } else if (parent instanceof Property) {
               parseForProperty((Property) parent, tag, qName, attributes);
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
