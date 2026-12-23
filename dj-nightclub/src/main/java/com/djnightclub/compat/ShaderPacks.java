package com.djnightclub.compat;

import com.djnightclub.DJNightclub;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

public final class ShaderPacks {
   private static boolean looked;
   private static Object api;
   private static MethodHandle inUse;
   private static MethodHandle shadowPass;

   private ShaderPacks() {
   }

   private static synchronized void lookUp() {
      if (!looked) {
         looked = true;

         try {
            Class<?> oclass = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = oclass.getMethod("getInstance").invoke((Object)null);
            MethodHandles.Lookup lookup = MethodHandles.publicLookup();
            inUse = lookup.findVirtual(oclass, "isShaderPackInUse", MethodType.methodType(Boolean.TYPE));
            shadowPass = lookup.findVirtual(oclass, "isRenderingShadowPass", MethodType.methodType(Boolean.TYPE));
            DJNightclub.LOGGER.info("DJ Nightclub: Iris/Oculus detectado; sin paquete de shaders todo funciona igual");
         } catch (ClassNotFoundException classnotfoundexception) {
         } catch (Throwable throwable) {
            api = null;
            DJNightclub.LOGGER.warn("DJ Nightclub: no se pudo usar la API de Iris/Oculus: {}", throwable.toString());
         }

      }
   }

   public static boolean installed() {
      lookUp();
      return api != null;
   }

   public static boolean active() {
      if (!installed()) {
         return false;
      } else {
         try {
            return (boolean)inUse.invoke(api);
         } catch (Throwable throwable) {
            fail(throwable);
            return false;
         }
      }
   }

   public static boolean shadowPass() {
      if (!installed()) {
         return false;
      } else {
         try {
            return (boolean)shadowPass.invoke(api);
         } catch (Throwable throwable) {
            fail(throwable);
            return false;
         }
      }
   }

   private static void fail(Throwable e) {
      if (api != null) {
         api = null;
         DJNightclub.LOGGER.warn("DJ Nightclub: la API de Iris/Oculus fall\u00f3; se ignora: {}", e.toString());
      }
   }
}
