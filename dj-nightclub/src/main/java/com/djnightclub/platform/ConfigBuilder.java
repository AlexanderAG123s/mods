package com.djnightclub.platform;

import java.util.List;
import java.util.function.Predicate;

public interface ConfigBuilder {
   ConfigBuilder push(String var1);

   ConfigBuilder pop();

   ConfigBuilder comment(String... var1);

   ConfigValue<Integer> defineInRange(String var1, int var2, int var3, int var4);

   ConfigValue<Double> defineInRange(String var1, double var2, double var4, double var6);

   ConfigValue<Boolean> define(String var1, boolean var2);

   ConfigValue<List<? extends String>> defineStringList(String var1, List<String> var2, Predicate<Object> var3);

   Object build();
}
