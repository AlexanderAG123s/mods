package com.djnightclub.util;

import com.djnightclub.platform.Services;
import java.util.function.Supplier;

public final class Sides {
   private Sides() {
   }

   public static void runOnClient(Supplier<Runnable> code) {
      if (Services.platform().isClient()) {
         code.get().run();
      }

   }
}
