package com.djnightclub.client.gui;

import com.djnightclub.DJNightclub;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.light.ColorMode;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightType;
import com.djnightclub.light.MovePattern;
import com.djnightclub.light.MovementMode;
import com.djnightclub.network.ControllerPackets;
import com.djnightclub.util.ModPaths;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import io.netty.buffer.Unpooled;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import net.minecraft.network.FriendlyByteBuf;

public final class LightPresets {
   public static final int MAX_PRESETS = 50;
   public static final int MAX_NAME = 32;
   private static final Gson GSON = (new GsonBuilder()).setPrettyPrinting().create();
   private static List<LightPresets.Preset> cache;

   private LightPresets() {
   }

   public static Path directory() {
      return ModPaths.loadout();
   }

   public static synchronized void refresh() {
      cache = null;
   }

   public static synchronized List<LightPresets.Preset> all() {
      if (cache == null) {
         importLegacy();
         cache = load();
      }

      return List.copyOf(cache);
   }

   public static synchronized LightPresets.Preset save(String name, Collection<ColoredLightBlockEntity> lights) {
      String s = name.strip();
      if (s.length() > 32) {
         s = s.substring(0, 32);
      }

      List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>();

      for(ColoredLightBlockEntity coloredlightblockentity : lights) {
         if (coloredlightblockentity.getNumber() > 0 && list.size() < 512) {
            list.add(new ControllerPackets.ApplyPreset.Entry(coloredlightblockentity.lightType(), coloredlightblockentity.getNumber(), LightConfig.of(coloredlightblockentity)));
         }
      }

      all();
      String s1 = s;

      for(LightPresets.Preset lightpresets$preset : cache) {
         if (lightpresets$preset.name().equalsIgnoreCase(s1) && lightpresets$preset.file() != null) {
            deleteFile(lightpresets$preset.file());
         }
      }

      LightPresets.Preset lightpresets$preset1 = write(s, list);
      cache = load();
      return lightpresets$preset1;
   }

   public static synchronized LightPresets.Preset replace(String replacing, String name, Collection<ColoredLightBlockEntity> lights) {
      if (replacing != null && !replacing.equalsIgnoreCase(name.strip())) {
         delete(replacing);
      }

      return save(name, lights);
   }

   public static synchronized void delete(String name) {
      for(LightPresets.Preset lightpresets$preset : all()) {
         if (lightpresets$preset.name().equals(name) && lightpresets$preset.file() != null) {
            deleteFile(lightpresets$preset.file());
         }
      }

      cache = load();
   }

   static String fileName(String name) {
      String s = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9\u00e1\u00e9\u00ed\u00f3\u00fa\u00f1\u00fc_-]+", "_").replaceAll("^_+|_+$", "");
      return (s.isEmpty() ? "preset" : s) + ".json";
   }

   private static LightPresets.Preset write(String name, List<ControllerPackets.ApplyPreset.Entry> entries) {
      JsonObject jsonobject = new JsonObject();
      jsonobject.addProperty("version", 3);
      jsonobject.addProperty("name", name);
      JsonArray jsonarray = new JsonArray();

      for(ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry : entries) {
         LightConfig lightconfig = controllerpackets$applypreset$entry.config();
         JsonObject jsonobject1 = new JsonObject();
         jsonobject1.addProperty("type", controllerpackets$applypreset$entry.type().name().toLowerCase(Locale.ROOT));
         jsonobject1.addProperty("number", controllerpackets$applypreset$entry.number());
         jsonobject1.addProperty("on", lightconfig.on());
         jsonobject1.addProperty("color", String.format("#%06X", lightconfig.color() & 16777215));
         jsonobject1.addProperty("intensity", lightconfig.intensity());
         jsonobject1.addProperty("colorMode", lightconfig.colorMode().name().toLowerCase(Locale.ROOT));
         jsonobject1.addProperty("speed", lightconfig.speed());
         jsonobject1.addProperty("movement", lightconfig.movement().name().toLowerCase(Locale.ROOT));
         jsonobject1.addProperty("pattern", lightconfig.pattern().name().toLowerCase(Locale.ROOT));
         jsonobject1.addProperty("pan", lightconfig.pan());
         jsonobject1.addProperty("tilt", lightconfig.tilt());
         jsonobject1.addProperty("beamWidth", lightconfig.beamWidth());
         jsonobject1.addProperty("variant", lightconfig.variant());
         jsonarray.add(jsonobject1);
      }

      jsonobject.add("lights", jsonarray);
      Path path = directory().resolve(fileName(name));

      try {
         Files.createDirectories(directory());
         Path path1 = path.resolveSibling(String.valueOf((Object)path.getFileName()) + ".tmp");
         Files.writeString(path1, GSON.toJson(jsonobject), StandardCharsets.UTF_8);
         Files.move(path1, path, StandardCopyOption.REPLACE_EXISTING);
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudo guardar el predeterminado {}: {}", name, ioexception.getMessage());
      }

      return new LightPresets.Preset(name, entries, path);
   }

   private static List<LightPresets.Preset> load() {
      List<LightPresets.Preset> list = new ArrayList<>();
      Path path = directory();
      if (!Files.isDirectory(path)) {
         return list;
      } else {
         List<Path> list1;
         try (Stream<Path> stream = Files.list(path)) {
            list1 = stream.filter((p) -> {
               return p.getFileName().toString().endsWith(".json");
            }).sorted(Comparator.comparing(LightPresets::modified).reversed()).limit(50L).toList();
         } catch (IOException ioexception) {
            return list;
         }

         for(Path path1 : list1) {
            try {
               JsonObject jsonobject = JsonParser.parseString(Files.readString(path1, StandardCharsets.UTF_8)).getAsJsonObject();
               List<ControllerPackets.ApplyPreset.Entry> list2 = new ArrayList<>();

               for(JsonElement jsonelement : jsonobject.getAsJsonArray("lights")) {
                  list2.add(readLight(jsonelement.getAsJsonObject()));
               }

               String s = jsonobject.has("name") ? jsonobject.get("name").getAsString() : path1.getFileName().toString().replace(".json", "");
               boolean flag = !jsonobject.has("version") || jsonobject.get("version").getAsInt() < 3;
               list.add(new LightPresets.Preset(s.length() > 32 ? s.substring(0, 32) : s, list2, path1, flag));
            } catch (Exception exception) {
               DJNightclub.LOGGER.warn("Predeterminado de luces no v\u00e1lido ({}): {}", path1.getFileName(), exception.toString());
            }
         }

         return list;
      }
   }

   private static ControllerPackets.ApplyPreset.Entry readLight(JsonObject j) {
      LightType lighttype = enumOf(LightType.class, j, "type", LightType.LAMP);
      int i = j.has("color") ? Integer.parseInt(j.get("color").getAsString().replace("#", ""), 16) : 16722120;
      LightConfig lightconfig = new LightConfig(!j.has("on") || j.get("on").getAsBoolean(), i, j.has("intensity") ? j.get("intensity").getAsInt() : 80, enumOf(ColorMode.class, j, "colorMode", ColorMode.FIXED), j.has("speed") ? j.get("speed").getAsFloat() : 1.0F, enumOf(MovementMode.class, j, "movement", MovementMode.AUTO), enumOf(MovePattern.class, j, "pattern", MovePattern.SWEEP), j.has("pan") ? j.get("pan").getAsFloat() : 0.0F, j.has("tilt") ? j.get("tilt").getAsFloat() : 30.0F, j.has("beamWidth") ? j.get("beamWidth").getAsFloat() : 8.0F, j.has("variant") ? j.get("variant").getAsInt() : 0);
      return new ControllerPackets.ApplyPreset.Entry(lighttype, j.get("number").getAsInt(), lightconfig);
   }

   private static <E extends Enum<E>> E enumOf(Class<E> type, JsonObject j, String key, E fallback) {
      if (!j.has(key)) {
         return fallback;
      } else {
         try {
            return Enum.valueOf(type, j.get(key).getAsString().toUpperCase(Locale.ROOT));
         } catch (IllegalArgumentException illegalargumentexception) {
            return fallback;
         }
      }
   }

   private static void importLegacy() {
      Path path = ModPaths.legacyRoot().resolve("light_presets.json");
      if (Files.isRegularFile(path)) {
         try {
            JsonArray jsonarray = JsonParser.parseString(Files.readString(path, StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("presets");
            int i = 0;

            for(JsonElement jsonelement : jsonarray) {
               JsonObject jsonobject = jsonelement.getAsJsonObject();
               List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>();

               for(JsonElement jsonelement1 : jsonobject.getAsJsonArray("lights")) {
                  JsonObject jsonobject1 = jsonelement1.getAsJsonObject();
                  FriendlyByteBuf friendlybytebuf = new FriendlyByteBuf(Unpooled.wrappedBuffer(Base64.getDecoder().decode(jsonobject1.get("config").getAsString())));
                  list.add(new ControllerPackets.ApplyPreset.Entry(LightType.byId(jsonobject1.get("type").getAsInt()), jsonobject1.get("number").getAsInt(), LightConfig.read(friendlybytebuf)));
               }

               String s = jsonobject.get("name").getAsString();
               if (!Files.exists(directory().resolve(fileName(s)))) {
                  write(s, list);
                  ++i;
               }
            }

            Files.delete(path);
            ModPaths.deleteIfEmpty(ModPaths.legacyRoot());
            DJNightclub.LOGGER.info("{} predeterminados de luces movidos a {}", i, directory());
         } catch (Exception exception) {
            DJNightclub.LOGGER.warn("No se pudieron importar los predeterminados antiguos ({}): {}", path, exception.toString());
         }

      }
   }

   private static FileTime modified(Path p) {
      try {
         return Files.getLastModifiedTime(p);
      } catch (IOException ioexception) {
         return FileTime.fromMillis(0L);
      }
   }

   private static void deleteFile(Path p) {
      try {
         Files.deleteIfExists(p);
      } catch (IOException ioexception) {
         DJNightclub.LOGGER.warn("No se pudo borrar {}: {}", p, ioexception.getMessage());
      }

   }

   public static record Preset(String name, List<ControllerPackets.ApplyPreset.Entry> entries, Path file, boolean legacyAim) {
      public Preset(String name, List<ControllerPackets.ApplyPreset.Entry> entries, Path file) {
         this(name, entries, file, false);
      }
   }
}
