package com.dianping.cat.support;

public final class StringUtils {
   private StringUtils() {
   }

   public static boolean isEmpty(String value) {
      return value == null || value.isEmpty();
   }

   public static boolean isNotEmpty(String value) {
      return !isEmpty(value);
   }
}
