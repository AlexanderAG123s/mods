package com.djnightclub.platform;

import com.djnightclub.network.ModPacket;
import java.nio.file.Path;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;

public interface Platform {
   String loaderName();

   Path configDir();

   Path gameDir();

   boolean isClient();

   boolean isModLoaded(String var1);

   void sendToServer(ModPacket var1);

   void sendToPlayer(ServerPlayer var1, ModPacket var2);

   <T> Platform.Registrar<T> registrar(ResourceKey<? extends Registry<T>> var1);

   ConfigBuilder configBuilder();

   @FunctionalInterface
   public interface Registrar<T> {
      <I extends T> Supplier<I> register(String var1, Supplier<? extends I> var2);
   }
}
