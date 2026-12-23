package com.djnightclub.util;

import java.io.IOException;

public final class ErrorText {
   public static final char SEP = '\u0001';

   private ErrorText() {
   }

   public static String encode(String key, Object... args) {
      StringBuilder stringbuilder = (new StringBuilder("@")).append(key);

      for(Object object : args) {
         stringbuilder.append('\u0001').append(object);
      }

      return stringbuilder.toString();
   }

   public static boolean isEncoded(String s) {
      return s != null && s.startsWith("@dj_nightclub.");
   }

   public static IOException io(String key, Object... args) {
      return new IOException(encode(key, args));
   }

   public static IOException io(Throwable cause, String key, Object... args) {
      return new IOException(encode(key, args), cause);
   }
}
