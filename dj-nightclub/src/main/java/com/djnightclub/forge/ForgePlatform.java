package com.djnightclub.forge;

import com.djnightclub.DJNightclub;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.network.ModPacket;
import com.djnightclub.platform.ConfigBuilder;
import com.djnightclub.platform.ConfigValue;
import com.djnightclub.platform.Platform;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.registries.DeferredRegister;

public final class ForgePlatform implements Platform {
   private static final String PROTOCOL = String.valueOf(ModNetwork.PROTOCOL_VERSION);
   private final Map<ResourceKey<?>, DeferredRegister<?>> registers = new LinkedHashMap<>();
   private SimpleChannel channel;
   private int nextPacketId = 0;

   public String loaderName() {
      return "Forge";
   }

   public Path configDir() {
      return FMLPaths.CONFIGDIR.get();
   }

   public Path gameDir() {
      return FMLPaths.GAMEDIR.get();
   }

   public boolean isClient() {
      return FMLEnvironment.dist == Dist.CLIENT;
   }

   public boolean isModLoaded(String modId) {
      return ModList.get().isLoaded(modId);
   }

   @SuppressWarnings({"unchecked", "rawtypes"})
   public <T> Platform.Registrar<T> registrar(ResourceKey<? extends Registry<T>> key) {
      final DeferredRegister<T> deferredregister = (DeferredRegister)this.registers.computeIfAbsent(key, (k) -> {
         return DeferredRegister.create((ResourceKey)k, "dj_nightclub");
      });
      return new Platform.Registrar<T>() {
         public <I extends T> Supplier<I> register(String name, Supplier<? extends I> factory) {
            return deferredregister.register(name, factory);
         }
      };
   }

   void registerAll(IEventBus modBus) {
      this.registers.values().forEach((r) -> {
         r.register(modBus);
      });
   }

   void registerNetwork() {
      if (this.channel == null) {
         this.channel = NetworkRegistry.newSimpleChannel(DJNightclub.id("main"), () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

         for(ModNetwork.PacketType<?> packettype : ModNetwork.types()) {
            this.add(packettype);
         }
      }
   }

   private <T extends ModPacket> void add(ModNetwork.PacketType<T> t) {
      NetworkDirection dir = t.direction() == ModNetwork.Direction.TO_SERVER ? NetworkDirection.PLAY_TO_SERVER : NetworkDirection.PLAY_TO_CLIENT;
      this.channel.registerMessage(this.nextPacketId++, t.clazz(), ModPacket::encode, t.decoder()::apply, (msg, ctxSup) -> {
         NetworkEvent.Context ctx = ctxSup.get();
         ctx.enqueueWork(() -> msg.handle(ctx::getSender));
         ctx.setPacketHandled(true);
      }, Optional.of(dir));
   }

   public void sendToServer(ModPacket packet) {
      this.channel.sendToServer(packet);
   }

   public void sendToPlayer(ServerPlayer player, ModPacket packet) {
      this.channel.send(PacketDistributor.PLAYER.with(() -> player), packet);
   }

   public ConfigBuilder configBuilder() {
      return new ForgePlatform.Builder();
   }

   private static final class Builder implements ConfigBuilder {
      private final ForgeConfigSpec.Builder b = new ForgeConfigSpec.Builder();

      public ConfigBuilder push(String path) {
         this.b.push(path);
         return this;
      }

      public ConfigBuilder pop() {
         this.b.pop();
         return this;
      }

      public ConfigBuilder comment(String... lines) {
         this.b.comment(lines);
         return this;
      }

      public ConfigValue<Integer> defineInRange(String path, int def, int min, int max) {
         return wrap(this.b.defineInRange(path, def, min, max));
      }

      public ConfigValue<Double> defineInRange(String path, double def, double min, double max) {
         return wrap(this.b.defineInRange(path, def, min, max));
      }

      public ConfigValue<Boolean> define(String path, boolean def) {
         return wrap(this.b.define(path, def));
      }

      public ConfigValue<List<? extends String>> defineStringList(String path, List<String> def, Predicate<Object> valid) {
         return wrap(this.b.defineListAllowEmpty(path, def, valid));
      }

      public Object build() {
         return this.b.build();
      }

      private static <T> ConfigValue<T> wrap(final ForgeConfigSpec.ConfigValue<T> v) {
         return new ConfigValue<T>() {
            public T get() {
               return v.get();
            }

            public void set(T value) {
               v.set(value);
            }

            public void save() {
               v.save();
            }
         };
      }
   }
}
