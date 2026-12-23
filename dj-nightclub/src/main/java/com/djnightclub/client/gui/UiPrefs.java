package com.djnightclub.client.gui;

import com.djnightclub.DJNightclub;
import com.djnightclub.util.ModPaths;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class UiPrefs {
   private static Properties props;

   private UiPrefs() {
   }

   private static Path file() {
      return ModPaths.root().resolve("ui.properties");
   }

   private static Properties props() {
      if (props == null) {
         props = new Properties();
         if (Files.isRegularFile(file())) {
            try (Reader reader = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
               props.load(reader);
            } catch (IOException ioexception) {
               DJNightclub.LOGGER.warn("No se pudo leer {}: {}", file(), ioexception.toString());
            }
         }
      }

      return props;
   }

   public static boolean getBool(String key, boolean def) {
      String s = props().getProperty(key);
      return s == null ? def : Boolean.parseBoolean(s);
   }

   public static void setBool(String key, boolean value) {
      props().setProperty(key, String.valueOf(value));

      try {
         Files.createDirectories(file().getParent());

         try (Writer writer = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
            props.store(writer, "DJ Nightclub: ajustes de las interfaces");
         }
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudo guardar {}: {}", file(), ioexception.toString());
      }

   }
}
