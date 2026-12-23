package com.djnightclub.platform;

import java.util.function.Supplier;

public interface ConfigValue<T> extends Supplier<T> {
   T get();

   void set(T var1);

   void save();
}
