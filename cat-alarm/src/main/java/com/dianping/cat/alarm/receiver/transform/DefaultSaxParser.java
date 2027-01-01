package com.dianping.cat.alarm.receiver.transform;

import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_DX;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_DXS;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_EMAIL;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_EMAILS;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_PHONE;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_PHONES;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_WEIXIN;
import static com.dianping.cat.alarm.receiver.Constants.ELEMENT_WEIXINS;

import static com.dianping.cat.alarm.receiver.Constants.ENTITY_ALERT_CONFIG;
import static com.dianping.cat.alarm.receiver.Constants.ENTITY_RECEIVER;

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

import com.dianping.cat.alarm.receiver.IEntity;
import com.dianping.cat.alarm.receiver.entity.AlertConfig;
import com.dianping.cat.alarm.receiver.entity.Receiver;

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

   public static AlertConfig parse(InputStream in) throws SAXException, IOException {
      return parseEntity(AlertConfig.class, new InputSource(removeBOM(in)));
   }

   public static AlertConfig parse(Reader reader) throws SAXException, IOException {
      return parseEntity(AlertConfig.class, new InputSource(removeBOM(reader)));
   }

   public static AlertConfig parse(String xml) throws SAXException, IOException {
      return parseEntity(AlertConfig.class, new InputSource(new StringReader(removeBOM(xml))));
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

         if (currentObj instanceof Receiver) {
            Receiver receiver = (Receiver) currentObj;

            if (ELEMENT_EMAIL.equals(currentTag)) {
               receiver.addEmail(getText());
            } else if (ELEMENT_DX.equals(currentTag)) {
               receiver.addDx(getText());
            } else if (ELEMENT_PHONE.equals(currentTag)) {
               receiver.addPhone(getText());
            } else if (ELEMENT_WEIXIN.equals(currentTag)) {
               receiver.addWeixin(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForAlertConfig(AlertConfig parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_RECEIVER.equals(qName)) {
         Receiver receiver = maker.buildReceiver(attributes);

         linker.onReceiver(parentObj, receiver);
         objs.push(receiver);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under alert-config!", qName));
      }

      tags.push(qName);
   }

   private void parseForReceiver(Receiver parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_EMAILS.equals(qName) || ELEMENT_EMAIL.equals(qName) || ELEMENT_DXS.equals(qName) || ELEMENT_DX.equals(qName) || ELEMENT_PHONES.equals(qName) || ELEMENT_PHONE.equals(qName) || ELEMENT_WEIXINS.equals(qName) || ELEMENT_WEIXIN.equals(qName)) {
         objs.push(parentObj);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under receiver!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_ALERT_CONFIG.equals(qName)) {
         AlertConfig alertConfig = maker.buildAlertConfig(attributes);

         entity = alertConfig;
         objs.push(alertConfig);
         tags.push(qName);
      } else if (ENTITY_RECEIVER.equals(qName)) {
         Receiver receiver = maker.buildReceiver(attributes);

         entity = receiver;
         objs.push(receiver);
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

            if (parent instanceof AlertConfig) {
               parseForAlertConfig((AlertConfig) parent, tag, qName, attributes);
            } else if (parent instanceof Receiver) {
               parseForReceiver((Receiver) parent, tag, qName, attributes);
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
