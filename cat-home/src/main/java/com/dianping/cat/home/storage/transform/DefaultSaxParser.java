package com.dianping.cat.home.storage.transform;

import static com.dianping.cat.home.storage.Constants.ELEMENT_PAR;
import static com.dianping.cat.home.storage.Constants.ELEMENT_PARS;

import static com.dianping.cat.home.storage.Constants.ENTITY_LINK;
import static com.dianping.cat.home.storage.Constants.ENTITY_STORAGE;
import static com.dianping.cat.home.storage.Constants.ENTITY_STORAGE_GROUP;
import static com.dianping.cat.home.storage.Constants.ENTITY_STORAGE_GROUP_CONFIG;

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

import com.dianping.cat.home.storage.IEntity;
import com.dianping.cat.home.storage.entity.Link;
import com.dianping.cat.home.storage.entity.Storage;
import com.dianping.cat.home.storage.entity.StorageGroup;
import com.dianping.cat.home.storage.entity.StorageGroupConfig;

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

   public static StorageGroupConfig parse(InputStream in) throws SAXException, IOException {
      return parseEntity(StorageGroupConfig.class, new InputSource(removeBOM(in)));
   }

   public static StorageGroupConfig parse(Reader reader) throws SAXException, IOException {
      return parseEntity(StorageGroupConfig.class, new InputSource(removeBOM(reader)));
   }

   public static StorageGroupConfig parse(String xml) throws SAXException, IOException {
      return parseEntity(StorageGroupConfig.class, new InputSource(new StringReader(removeBOM(xml))));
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

         if (currentObj instanceof Link) {
            Link link = (Link) currentObj;

            if (ELEMENT_PAR.equals(currentTag)) {
               link.addPar(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForLink(Link parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_PARS.equals(qName) || ELEMENT_PAR.equals(qName)) {
         objs.push(parentObj);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under link!", qName));
      }

      tags.push(qName);
   }

   private void parseForStorage(Storage parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForStorageGroup(StorageGroup parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_LINK.equals(qName)) {
         Link link = maker.buildLink(attributes);

         linker.onLink(parentObj, link);
         objs.push(link);
      } else if (ENTITY_STORAGE.equals(qName)) {
         Storage storage = maker.buildStorage(attributes);

         linker.onStorage(parentObj, storage);
         objs.push(storage);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under storage-group!", qName));
      }

      tags.push(qName);
   }

   private void parseForStorageGroupConfig(StorageGroupConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_STORAGE_GROUP.equals(qName)) {
         StorageGroup storageGroup = maker.buildStorageGroup(attributes);

         linker.onStorageGroup(parentObj, storageGroup);
         objs.push(storageGroup);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under storage-group-config!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_STORAGE_GROUP_CONFIG.equals(qName)) {
         StorageGroupConfig storageGroupConfig = maker.buildStorageGroupConfig(attributes);

         entity = storageGroupConfig;
         objs.push(storageGroupConfig);
         tags.push(qName);
      } else if (ENTITY_STORAGE_GROUP.equals(qName)) {
         StorageGroup storageGroup = maker.buildStorageGroup(attributes);

         entity = storageGroup;
         objs.push(storageGroup);
         tags.push(qName);
      } else if (ENTITY_LINK.equals(qName)) {
         Link link = maker.buildLink(attributes);

         entity = link;
         objs.push(link);
         tags.push(qName);
      } else if (ENTITY_STORAGE.equals(qName)) {
         Storage storage = maker.buildStorage(attributes);

         entity = storage;
         objs.push(storage);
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

            if (parent instanceof StorageGroupConfig) {
               parseForStorageGroupConfig((StorageGroupConfig) parent, tag, qName, attributes);
            } else if (parent instanceof StorageGroup) {
               parseForStorageGroup((StorageGroup) parent, tag, qName, attributes);
            } else if (parent instanceof Link) {
               parseForLink((Link) parent, tag, qName, attributes);
            } else if (parent instanceof Storage) {
               parseForStorage((Storage) parent, tag, qName, attributes);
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
