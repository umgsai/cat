package com.dianping.cat.status.model.transform;

import static com.dianping.cat.status.model.Constants.ELEMENT_DESCRIPTION;
import static com.dianping.cat.status.model.Constants.ELEMENT_DUMP;
import static com.dianping.cat.status.model.Constants.ELEMENT_JAVA_CLASSPATH;
import static com.dianping.cat.status.model.Constants.ELEMENT_USER_DIR;

import static com.dianping.cat.status.model.Constants.ENTITY_DISK;
import static com.dianping.cat.status.model.Constants.ENTITY_DISK_VOLUME;
import static com.dianping.cat.status.model.Constants.ENTITY_EXTENSION;
import static com.dianping.cat.status.model.Constants.ENTITY_EXTENSIONDETAIL;
import static com.dianping.cat.status.model.Constants.ENTITY_GC;
import static com.dianping.cat.status.model.Constants.ENTITY_MEMORY;
import static com.dianping.cat.status.model.Constants.ENTITY_MESSAGE;
import static com.dianping.cat.status.model.Constants.ENTITY_OS;
import static com.dianping.cat.status.model.Constants.ENTITY_RUNTIME;
import static com.dianping.cat.status.model.Constants.ENTITY_STATUS;
import static com.dianping.cat.status.model.Constants.ENTITY_THREAD;

import java.io.IOException;
import java.util.Stack;

import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.Attributes;
import org.xml.sax.InputSource;
import org.xml.sax.SAXException;
import org.xml.sax.helpers.DefaultHandler;

import com.dianping.cat.status.model.IEntity;
import com.dianping.cat.status.model.entity.DiskInfo;
import com.dianping.cat.status.model.entity.DiskVolumeInfo;
import com.dianping.cat.status.model.entity.Extension;
import com.dianping.cat.status.model.entity.ExtensionDetail;
import com.dianping.cat.status.model.entity.GcInfo;
import com.dianping.cat.status.model.entity.MemoryInfo;
import com.dianping.cat.status.model.entity.MessageInfo;
import com.dianping.cat.status.model.entity.OsInfo;
import com.dianping.cat.status.model.entity.RuntimeInfo;
import com.dianping.cat.status.model.entity.StatusInfo;
import com.dianping.cat.status.model.entity.ThreadsInfo;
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
         String currentTag = tags.pop();

         if (currentObj instanceof RuntimeInfo) {
            RuntimeInfo runtime = (RuntimeInfo) currentObj;

            if (ELEMENT_USER_DIR.equals(currentTag)) {
               runtime.setUserDir(getText());
            } else if (ELEMENT_JAVA_CLASSPATH.equals(currentTag)) {
               runtime.setJavaClasspath(getText());
            }
         } else if (currentObj instanceof ThreadsInfo) {
            ThreadsInfo thread = (ThreadsInfo) currentObj;

            if (ELEMENT_DUMP.equals(currentTag)) {
               thread.setDump(getText());
            }
         } else if (currentObj instanceof Extension) {
            Extension extension = (Extension) currentObj;

            if (ELEMENT_DESCRIPTION.equals(currentTag)) {
               extension.setDescription(getText());
            }
         }
      }

      text.setLength(0);
   }

   protected String getText() {
      return text.toString();
   }

   private void parseForDisk(DiskInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_DISK_VOLUME.equals(qName)) {
         DiskVolumeInfo diskVolume = maker.buildDiskVolume(attributes);

         linker.onDiskVolume(parentObj, diskVolume);
         objs.push(diskVolume);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under disk!", qName));
      }

      tags.push(qName);
   }

   private void parseForDiskVolume(DiskVolumeInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForExtension(Extension parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_DESCRIPTION.equals(qName)) {
         objs.push(parentObj);
      } else if (ENTITY_EXTENSIONDETAIL.equals(qName)) {
         ExtensionDetail extensionDetail = maker.buildExtensionDetail(attributes);

         linker.onExtensionDetail(parentObj, extensionDetail);
         objs.push(extensionDetail);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under extension!", qName));
      }

      tags.push(qName);
   }

   private void parseForExtensionDetail(ExtensionDetail parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForGc(GcInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForMemory(MemoryInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_GC.equals(qName)) {
         GcInfo gc = maker.buildGc(attributes);

         linker.onGc(parentObj, gc);
         objs.push(gc);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under memory!", qName));
      }

      tags.push(qName);
   }

   private void parseForMessage(MessageInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForOs(OsInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      objs.push(parentObj);
      tags.push(qName);
   }

   private void parseForRuntime(RuntimeInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_USER_DIR.equals(qName) || ELEMENT_JAVA_CLASSPATH.equals(qName)) {
         objs.push(parentObj);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under runtime!", qName));
      }

      tags.push(qName);
   }

   private void parseForStatus(StatusInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ENTITY_RUNTIME.equals(qName)) {
         RuntimeInfo runtime = maker.buildRuntime(attributes);

         linker.onRuntime(parentObj, runtime);
         objs.push(runtime);
      } else if (ENTITY_OS.equals(qName)) {
         OsInfo os = maker.buildOs(attributes);

         linker.onOs(parentObj, os);
         objs.push(os);
      } else if (ENTITY_DISK.equals(qName)) {
         DiskInfo disk = maker.buildDisk(attributes);

         linker.onDisk(parentObj, disk);
         objs.push(disk);
      } else if (ENTITY_MEMORY.equals(qName)) {
         MemoryInfo memory = maker.buildMemory(attributes);

         linker.onMemory(parentObj, memory);
         objs.push(memory);
      } else if (ENTITY_THREAD.equals(qName)) {
         ThreadsInfo thread = maker.buildThread(attributes);

         linker.onThread(parentObj, thread);
         objs.push(thread);
      } else if (ENTITY_MESSAGE.equals(qName)) {
         MessageInfo message = maker.buildMessage(attributes);

         linker.onMessage(parentObj, message);
         objs.push(message);
      } else if (ENTITY_EXTENSION.equals(qName)) {
         Extension extension = maker.buildExtension(attributes);

         linker.onExtension(parentObj, extension);
         objs.push(extension);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under status!", qName));
      }

      tags.push(qName);
   }

   private void parseForThread(ThreadsInfo parentObj, String parentTag, String qName, Attributes attributes) throws SAXException {
      if (ELEMENT_DUMP.equals(qName)) {
         objs.push(parentObj);
      } else {
         throw new SAXException(String.format("Element(%s) is not expected under thread!", qName));
      }

      tags.push(qName);
   }

   private void parseRoot(String qName, Attributes attributes) throws SAXException {
      if (ENTITY_STATUS.equals(qName)) {
         StatusInfo status = maker.buildStatus(attributes);

         root = status;
         objs.push(status);
         tags.push(qName);
      } else if (ENTITY_RUNTIME.equals(qName)) {
         RuntimeInfo runtime = maker.buildRuntime(attributes);

         root = runtime;
         objs.push(runtime);
         tags.push(qName);
      } else if (ENTITY_OS.equals(qName)) {
         OsInfo os = maker.buildOs(attributes);

         root = os;
         objs.push(os);
         tags.push(qName);
      } else if (ENTITY_MEMORY.equals(qName)) {
         MemoryInfo memory = maker.buildMemory(attributes);

         root = memory;
         objs.push(memory);
         tags.push(qName);
      } else if (ENTITY_THREAD.equals(qName)) {
         ThreadsInfo thread = maker.buildThread(attributes);

         root = thread;
         objs.push(thread);
         tags.push(qName);
      } else if (ENTITY_DISK.equals(qName)) {
         DiskInfo disk = maker.buildDisk(attributes);

         root = disk;
         objs.push(disk);
         tags.push(qName);
      } else if (ENTITY_DISK_VOLUME.equals(qName)) {
         DiskVolumeInfo diskVolume = maker.buildDiskVolume(attributes);

         root = diskVolume;
         objs.push(diskVolume);
         tags.push(qName);
      } else if (ENTITY_MESSAGE.equals(qName)) {
         MessageInfo message = maker.buildMessage(attributes);

         root = message;
         objs.push(message);
         tags.push(qName);
      } else if (ENTITY_GC.equals(qName)) {
         GcInfo gc = maker.buildGc(attributes);

         root = gc;
         objs.push(gc);
         tags.push(qName);
      } else if (ENTITY_EXTENSION.equals(qName)) {
         Extension extension = maker.buildExtension(attributes);

         root = extension;
         objs.push(extension);
         tags.push(qName);
      } else if (ENTITY_EXTENSIONDETAIL.equals(qName)) {
         ExtensionDetail extensionDetail = maker.buildExtensionDetail(attributes);

         root = extensionDetail;
         objs.push(extensionDetail);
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

            if (parent instanceof StatusInfo) {
               parseForStatus((StatusInfo) parent, tag, qName, attributes);
            } else if (parent instanceof RuntimeInfo) {
               parseForRuntime((RuntimeInfo) parent, tag, qName, attributes);
            } else if (parent instanceof OsInfo) {
               parseForOs((OsInfo) parent, tag, qName, attributes);
            } else if (parent instanceof MemoryInfo) {
               parseForMemory((MemoryInfo) parent, tag, qName, attributes);
            } else if (parent instanceof ThreadsInfo) {
               parseForThread((ThreadsInfo) parent, tag, qName, attributes);
            } else if (parent instanceof DiskInfo) {
               parseForDisk((DiskInfo) parent, tag, qName, attributes);
            } else if (parent instanceof DiskVolumeInfo) {
               parseForDiskVolume((DiskVolumeInfo) parent, tag, qName, attributes);
            } else if (parent instanceof MessageInfo) {
               parseForMessage((MessageInfo) parent, tag, qName, attributes);
            } else if (parent instanceof GcInfo) {
               parseForGc((GcInfo) parent, tag, qName, attributes);
            } else if (parent instanceof Extension) {
               parseForExtension((Extension) parent, tag, qName, attributes);
            } else if (parent instanceof ExtensionDetail) {
               parseForExtensionDetail((ExtensionDetail) parent, tag, qName, attributes);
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
