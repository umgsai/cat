package com.dianping.cat.home.jar.transform;

import static com.dianping.cat.home.jar.Constants.ATTR_DOMAIN;
import static com.dianping.cat.home.jar.Constants.ATTR_ENDTIME;
import static com.dianping.cat.home.jar.Constants.ATTR_ID;
import static com.dianping.cat.home.jar.Constants.ATTR_STARTTIME;
import static com.dianping.cat.home.jar.Constants.ATTR_VERSION;

import org.apache.commons.lang3.StringUtils;
import org.xml.sax.Attributes;

import com.dianping.cat.home.jar.entity.Domain;
import com.dianping.cat.home.jar.entity.Jar;
import com.dianping.cat.home.jar.entity.JarReport;
import com.dianping.cat.home.jar.entity.Machine;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class DefaultSaxMaker implements IMaker<Attributes> {

   @Override
   public Domain buildDomain(Attributes attributes) {
      String id = attributes.getValue(ATTR_ID);
      Domain domain = new Domain(id);

      return domain;
   }

   @Override
   public Jar buildJar(Attributes attributes) {
      String id = attributes.getValue(ATTR_ID);
      String version = attributes.getValue(ATTR_VERSION);
      Jar jar = new Jar();

      if (id != null) {
         jar.setId(id);
      }

      if (version != null) {
         jar.setVersion(version);
      }

      return jar;
   }

   @Override
   public JarReport buildJarReport(Attributes attributes) {
      String domain = attributes.getValue(ATTR_DOMAIN);
      String startTime = attributes.getValue(ATTR_STARTTIME);
      String endTime = attributes.getValue(ATTR_ENDTIME);
      JarReport jarReport = new JarReport();

      if (domain != null) {
         jarReport.setDomain(domain);
      }

      if (startTime != null) {
         jarReport.setStartTime(toDate(startTime, "yyyy-MM-dd HH:mm:ss", null));
      }

      if (endTime != null) {
         jarReport.setEndTime(toDate(endTime, "yyyy-MM-dd HH:mm:ss", null));
      }

      return jarReport;
   }

   @Override
   public Machine buildMachine(Attributes attributes) {
      String id = attributes.getValue(ATTR_ID);
      Machine machine = new Machine(id);

      return machine;
   }

   @SuppressWarnings("unchecked")
   protected <T> T convert(Class<T> type, String value, T defaultValue) {
      if (StringUtils.isEmpty(value)) {
         return defaultValue;
      }

      if (type == Boolean.class || type == Boolean.TYPE) {
         return (T) Boolean.valueOf(value);
      } else if (type == Integer.class || type == Integer.TYPE) {
         return (T) Integer.valueOf(value);
      } else if (type == Long.class || type == Long.TYPE) {
         return (T) Long.valueOf(value);
      } else if (type == Short.class || type == Short.TYPE) {
         return (T) Short.valueOf(value);
      } else if (type == Float.class || type == Float.TYPE) {
         return (T) Float.valueOf(value);
      } else if (type == Double.class || type == Double.TYPE) {
         return (T) Double.valueOf(value);
      } else if (type == Byte.class || type == Byte.TYPE) {
         return (T) Byte.valueOf(value);
      } else if (type == Character.class || type == Character.TYPE) {
         return (T) (Character) value.charAt(0);
      } else {
         return (T) value;
      }
   }

   protected java.util.Date toDate(String str, String format, java.util.Date defaultValue) {
      if (StringUtils.isEmpty(str)) {
         return defaultValue;
      }

      try {
         return new java.text.SimpleDateFormat(format).parse(str);
      } catch (java.text.ParseException e) {
         log.warn("Unable to parse the date.", e);
         throw new RuntimeException(String.format("Unable to parse date(%s) in format(%s)!", str, format), e);
      }
   }
}
