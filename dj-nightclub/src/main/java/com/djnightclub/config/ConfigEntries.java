package com.djnightclub.config;

import com.djnightclub.platform.ConfigBuilder;
import com.djnightclub.platform.ConfigValue;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

public final class ConfigEntries {
   private static final List<ConfigEntries.Entry> COMMON = new ArrayList<>();
   private static final List<ConfigEntries.Entry> CLIENT = new ArrayList<>();

   private ConfigEntries() {
   }

   public static List<ConfigEntries.Entry> common() {
      return Collections.unmodifiableList(COMMON);
   }

   public static List<ConfigEntries.Entry> client() {
      return Collections.unmodifiableList(CLIENT);
   }

   static ConfigBuilder recording(ConfigBuilder inner, boolean client) {
      return new ConfigEntries.Recording(inner, client ? CLIENT : COMMON);
   }

   public static record Entry(String path, ConfigEntries.Kind kind, ConfigValue<?> value, double min, double max, Object def, String comment) {
   }

   public static enum Kind {
      BOOL,
      INT,
      DOUBLE,
      LIST;
   }

   private static final class Recording implements ConfigBuilder {
      private final ConfigBuilder inner;
      private final List<ConfigEntries.Entry> out;
      private final Deque<String> path = new ArrayDeque<>();
      private String comment = "";

      Recording(ConfigBuilder inner, List<ConfigEntries.Entry> out) {
         this.inner = inner;
         this.out = out;
      }

      private String full(String name) {
         StringBuilder stringbuilder = new StringBuilder();

         for(String s : this.path) {
            stringbuilder.append(s).append('.');
         }

         return stringbuilder.append(name).toString();
      }

      private <T> ConfigValue<T> add(String name, ConfigEntries.Kind kind, ConfigValue<T> v, double min, double max, Object def) {
         this.out.add(new ConfigEntries.Entry(this.full(name), kind, v, min, max, def, this.comment));
         this.comment = "";
         return v;
      }

      public ConfigBuilder push(String p) {
         this.inner.push(p);
         this.path.addLast(p);
         return this;
      }

      public ConfigBuilder pop() {
         this.inner.pop();
         this.path.removeLast();
         return this;
      }

      public ConfigBuilder comment(String... lines) {
         this.inner.comment(lines);
         this.comment = String.join(" ", lines);
         return this;
      }

      public ConfigValue<Integer> defineInRange(String p, int def, int min, int max) {
         return this.add(p, ConfigEntries.Kind.INT, this.inner.defineInRange(p, def, min, max), (double)min, (double)max, def);
      }

      public ConfigValue<Double> defineInRange(String p, double def, double min, double max) {
         return this.add(p, ConfigEntries.Kind.DOUBLE, this.inner.defineInRange(p, def, min, max), min, max, def);
      }

      public ConfigValue<Boolean> define(String p, boolean def) {
         return this.add(p, ConfigEntries.Kind.BOOL, this.inner.define(p, def), 0.0D, 1.0D, def);
      }

      public ConfigValue<List<? extends String>> defineStringList(String p, List<String> def, Predicate<Object> valid) {
         return this.add(p, ConfigEntries.Kind.LIST, this.inner.defineStringList(p, def, valid), 0.0D, 0.0D, def);
      }

      public Object build() {
         return this.inner.build();
      }
   }
}
