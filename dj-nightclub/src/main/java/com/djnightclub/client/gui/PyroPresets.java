package com.djnightclub.client.gui;

import com.djnightclub.DJNightclub;
import com.djnightclub.pyro.PyroType;
import com.djnightclub.util.ModPaths;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public final class PyroPresets {
   public static final int MAX_NAME = 24;
   public static final int MAX_PRESETS = 24;
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private static List<PyroPresets.Preset> cache;

   private PyroPresets() {
   }

   private static Path file() {
      return ModPaths.root().resolve("pyro_presets.json");
   }

   public static List<PyroPresets.Preset> all() {
      if (cache == null) {
         cache = load();
      }

      return List.copyOf(cache);
   }

   private static List<PyroPresets.Preset> load() {
      List<PyroPresets.Preset> list = new ArrayList<>();
      Path path = file();
      if (!Files.isRegularFile(path)) {
         return list;
      } else {
         try {
            JsonElement jsonelement = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8));
            if (!jsonelement.isJsonArray()) {
               return list;
            }

            for(JsonElement jsonelement1 : jsonelement.getAsJsonArray()) {
               if (jsonelement1.isJsonObject() && list.size() < 24) {
                  JsonObject jsonobject = jsonelement1.getAsJsonObject();
                  String s = clean(jsonobject.has("name") ? jsonobject.get("name").getAsString() : "");
                  EnumSet<PyroType> enumset = EnumSet.noneOf(PyroType.class);
                  if (jsonobject.has("types") && jsonobject.get("types").isJsonArray()) {
                     for(JsonElement jsonelement2 : jsonobject.getAsJsonArray("types")) {
                        try {
                           enumset.add(PyroType.valueOf(jsonelement2.getAsString()));
                        } catch (UnsupportedOperationException | IllegalArgumentException illegalargumentexception) {
                        }
                     }
                  }

                  if (!s.isEmpty() && !enumset.isEmpty()) {
                     list.add(new PyroPresets.Preset(s, enumset));
                  }
               }
            }
         } catch (RuntimeException | IOException ioexception) {
            DJNightclub.LOGGER.warn("No se pudieron leer los predeterminados de pirotecnia: {}", ioexception.toString());
         }

         return list;
      }
   }

   private static void store() {
      JsonArray jsonarray = new JsonArray();

      for(PyroPresets.Preset pyropresets$preset : cache) {
         JsonObject jsonobject = new JsonObject();
         jsonobject.addProperty("name", pyropresets$preset.name());
         JsonArray jsonarray1 = new JsonArray();

         for(PyroType pyrotype : pyropresets$preset.types()) {
            jsonarray1.add(pyrotype.name());
         }

         jsonobject.add("types", jsonarray1);
         jsonarray.add(jsonobject);
      }

      try {
         Files.createDirectories(file().getParent());
         Files.writeString(file(), GSON.toJson(jsonarray), StandardCharsets.UTF_8);
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudieron guardar los predeterminados de pirotecnia: {}", ioexception.toString());
      }

   }

   static String clean(String name) {
      StringBuilder stringbuilder = new StringBuilder();

      for(char c0 : name.toCharArray()) {
         if (c0 >= ' ' && c0 != 127 && c0 != 167 && stringbuilder.length() < 24) {
            stringbuilder.append(c0);
         }
      }

      return stringbuilder.toString().strip();
   }

   public static PyroPresets.Preset save(String replacing, String name, Set<PyroType> types) {
      if (cache == null) {
         cache = load();
      }

      String s = clean(name);
      if (!s.isEmpty() && !types.isEmpty()) {
         PyroPresets.Preset pyropresets$preset = new PyroPresets.Preset(s, EnumSet.copyOf(types));
         int i = -1;

         for(int j = 0; j < cache.size(); ++j) {
            String s1 = cache.get(j).name();
            if ((s1.equals(replacing) || s1.equals(s)) && i < 0) {
               i = j;
            }
         }

         cache.removeIf((q) -> {
            return q.name().equals(replacing) || q.name().equals(s);
         });
         if (i < 0 || i > cache.size()) {
            i = cache.size();
         }

         if (cache.size() >= 24) {
            return null;
         } else {
            cache.add(i, pyropresets$preset);
            store();
            return pyropresets$preset;
         }
      } else {
         return null;
      }
   }

   public static void delete(String name) {
      if (cache == null) {
         cache = load();
      }

      if (cache.removeIf((p) -> {
         return p.name().equals(name);
      })) {
         store();
      }

   }

   public static record Preset(String name, Set<PyroType> types) {
      public int mask() {
         int i = 0;

         for(PyroType pyrotype : this.types) {
            i |= 1 << pyrotype.ordinal();
         }

         return i;
      }
   }
}
