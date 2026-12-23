package com.djnightclub.network;

import com.djnightclub.advancement.ModAdvancements;
import com.djnightclub.block.entity.ColoredLightBlockEntity;
import com.djnightclub.block.entity.LightControllerBlockEntity;
import com.djnightclub.block.entity.NeonSignBlockEntity;
import com.djnightclub.block.entity.PyroControllerBlockEntity;
import com.djnightclub.block.entity.PyroMachineBlockEntity;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.item.LightRemoteItem;
import com.djnightclub.light.LightConfig;
import com.djnightclub.light.LightGroupService;
import com.djnightclub.light.LightType;
import com.djnightclub.pyro.PyroType;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;

public final class ControllerPackets {
   private ControllerPackets() {
   }

   static boolean near(ServerPlayer player, BlockPos pos) {
      return SubLevels.distSq(player.level(), player.position(), Vec3.atCenterOf(pos)) <= DJNightclubConfig.interactDistanceSq();
   }

   public static record ApplyPreset(BlockPos controller, List<ControllerPackets.ApplyPreset.Entry> entries, boolean legacyAim) implements ModPacket {
      public static final int MAX_ENTRIES = 512;

      public ApplyPreset(BlockPos controller, List<ControllerPackets.ApplyPreset.Entry> entries) {
         this(controller, entries, false);
      }

      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeVarInt(Math.min(this.entries.size(), 512));

         for(int i = 0; i < Math.min(this.entries.size(), 512); ++i) {
            ControllerPackets.ApplyPreset.Entry controllerpackets$applypreset$entry = this.entries.get(i);
            buf.writeVarInt(controllerpackets$applypreset$entry.type().ordinal());
            buf.writeVarInt(controllerpackets$applypreset$entry.number());
            controllerpackets$applypreset$entry.config().write(buf);
         }

         buf.writeBoolean(this.legacyAim);
      }

      public static ControllerPackets.ApplyPreset decode(FriendlyByteBuf buf) {
         BlockPos blockpos = buf.readBlockPos();
         int i = buf.readVarInt();
         if (i >= 0 && i <= 512) {
            List<ControllerPackets.ApplyPreset.Entry> list = new ArrayList<>(i);

            for(int j = 0; j < i; ++j) {
               list.add(new ControllerPackets.ApplyPreset.Entry(LightType.byId(buf.readVarInt()), buf.readVarInt(), LightConfig.read(buf)));
            }

            return new ControllerPackets.ApplyPreset(blockpos, list, buf.readBoolean());
         } else {
            throw new IllegalArgumentException("Predeterminado demasiado grande: " + i);
         }
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class, 250L).ifPresent((c) -> {
            int i = LightGroupService.applyPreset(c.getLevel(), this.controller, this.entries, this.legacyAim);
            ServerPlayer serverplayer = ctx.sender();
            if (serverplayer != null) {
               serverplayer.displayClientMessage(Component.translatable("dj_nightclub.message.preset_applied", new Object[]{i}), true);
            }

         });
      }

      public static record Entry(LightType type, int number, LightConfig config) {
      }
   }

   public static record Pyro(BlockPos controller, PyroType pyroType, int operation, int ticks, int mask) implements ModPacket {
      public static final int PULSE = 0;
      public static final int CONTINUOUS_ON = 1;
      public static final int OFF = 2;
      private static final int MAX_TICKS = 1200;

      public Pyro(BlockPos controller, PyroType pyroType, int operation, int ticks) {
         this(controller, pyroType, operation, ticks, 0);
      }

      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeVarInt(this.pyroType == null ? -1 : this.pyroType.ordinal());
         buf.writeVarInt(this.operation);
         buf.writeVarInt(this.ticks);
         buf.writeVarInt(this.mask);
      }

      public static ControllerPackets.Pyro decode(FriendlyByteBuf buf) {
         BlockPos blockpos = buf.readBlockPos();
         int i = buf.readVarInt();
         return new ControllerPackets.Pyro(blockpos, i < 0 ? null : PyroType.byId(i), buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
      }

      private boolean includes(PyroType type) {
         if (this.pyroType != null) {
            return type == this.pyroType;
         } else {
            return this.mask == 0 || (this.mask & 1 << type.ordinal()) != 0;
         }
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, PyroControllerBlockEntity.class, 150L).ifPresent((c) -> {
            List<PyroMachineBlockEntity> list = LightGroupService.findInArea(c.getLevel(), this.controller, LightGroupService.range(), PyroMachineBlockEntity.class);
            int i = 0;
            EnumSet<PyroType> enumset = EnumSet.noneOf(PyroType.class);

            for(PyroMachineBlockEntity pyromachineblockentity : list) {
               if (this.includes(pyromachineblockentity.pyroType())) {
                  ++i;
                  enumset.add(pyromachineblockentity.pyroType());
                  switch (this.operation) {
                     case 0:
                        pyromachineblockentity.activate(Math.max(1, Math.min(this.ticks, 1200)));
                        break;
                     case 1:
                        pyromachineblockentity.setContinuous(true);
                        break;
                     case 2:
                        pyromachineblockentity.setContinuous(false);
                  }
               }
            }

            ServerPlayer serverplayer = ctx.sender();
            if (serverplayer != null && this.pyroType == null && this.mask == 0 && this.operation != 2) {
               ModAdvancements.checkPyro(serverplayer, enumset);
            }

            if (serverplayer != null) {
               Component component = this.pyroType != null ? Component.translatable(this.pyroType.translationKey()) : Component.translatable(this.mask == 0 ? "dj_nightclub.gui.pyro_all" : "dj_nightclub.gui.pyro_preset_machines");
               serverplayer.displayClientMessage(Component.translatable("dj_nightclub.message.pyro_updated", new Object[]{i, component}), true);
            }

         });
      }
   }

   public static record Refresh(BlockPos controller) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
      }

      public static ControllerPackets.Refresh decode(FriendlyByteBuf buf) {
         return new ControllerPackets.Refresh(buf.readBlockPos());
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class, 500L).ifPresent((c) -> {
            LightGroupService.ensureNumbers(c.getLevel(), this.controller);
         });
      }
   }

   public static record Renumber(BlockPos controller, BlockPos target, int number) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeBlockPos(this.target);
         buf.writeVarInt(this.number);
      }

      public static ControllerPackets.Renumber decode(FriendlyByteBuf buf) {
         return new ControllerPackets.Renumber(buf.readBlockPos(), buf.readBlockPos(), buf.readVarInt());
      }

      public void handle(PacketContext ctx) {
         ServerPlayer serverplayer = ctx.sender();
         if (serverplayer != null && holdsRemoteLinkedTo(serverplayer, this.controller)) {
            PacketValidation.blockEntity(ctx, this.target, ColoredLightBlockEntity.class).ifPresent((light) -> {
               if (LightGroupService.inArea(light.getLevel(), this.controller, this.target, LightGroupService.range())) {
                  if (light.getLevel().getBlockEntity(this.controller) instanceof LightControllerBlockEntity) {
                     int i = light.getNumber();
                     ColoredLightBlockEntity coloredlightblockentity = LightGroupService.renumber(light.getLevel(), this.controller, light, this.number);
                     Component component = Component.translatable(light.lightType().translationKey());
                     serverplayer.displayClientMessage(coloredlightblockentity != null ? Component.translatable("dj_nightclub.remote.swapped", new Object[]{component, light.getNumber(), i}) : Component.translatable("dj_nightclub.remote.renumbered", new Object[]{component, light.getNumber()}), true);
                  }
               }
            });
         }
      }

      private static boolean holdsRemoteLinkedTo(ServerPlayer player, BlockPos controller) {
         for(InteractionHand interactionhand : InteractionHand.values()) {
            ItemStack itemstack = player.getItemInHand(interactionhand);
            if (itemstack.getItem() instanceof LightRemoteItem) {
               Optional<LightRemoteItem.Link> optional = LightRemoteItem.link(itemstack);
               if (optional.isPresent() && optional.get().pos().equals(controller) && optional.get().dimension().equals(player.level().dimension().location())) {
                  return true;
               }
            }
         }

         return false;
      }
   }

   public static record SetLight(BlockPos controller, BlockPos target, LightConfig config) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeBlockPos(this.target);
         this.config.write(buf);
      }

      public static ControllerPackets.SetLight decode(FriendlyByteBuf buf) {
         return new ControllerPackets.SetLight(buf.readBlockPos(), buf.readBlockPos(), LightConfig.read(buf));
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class).ifPresent((c) -> {
            if (LightGroupService.inArea(c.getLevel(), this.controller, this.target, LightGroupService.range())) {
               if (c.getLevel().isLoaded(this.target)) {
                  BlockEntity blockentity = c.getLevel().getBlockEntity(this.target);
                  if (blockentity instanceof ColoredLightBlockEntity) {
                     ColoredLightBlockEntity coloredlightblockentity = (ColoredLightBlockEntity)blockentity;
                     coloredlightblockentity.applyConfig(this.config);
                  }

               }
            }
         });
      }
   }

   public static record SetNeonText(BlockPos controller, BlockPos target, String text) implements ModPacket {
      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeBlockPos(this.target);
         buf.writeUtf(this.text, 64);
      }

      public static ControllerPackets.SetNeonText decode(FriendlyByteBuf buf) {
         return new ControllerPackets.SetNeonText(buf.readBlockPos(), buf.readBlockPos(), buf.readUtf(64));
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class, 150L).ifPresent((c) -> {
            if (LightGroupService.inArea(c.getLevel(), this.controller, this.target, LightGroupService.range())) {
               if (c.getLevel().isLoaded(this.target)) {
                  BlockEntity blockentity = c.getLevel().getBlockEntity(this.target);
                  if (blockentity instanceof NeonSignBlockEntity) {
                     NeonSignBlockEntity neonsignblockentity = (NeonSignBlockEntity)blockentity;
                     neonsignblockentity.setText(this.text);
                  }

               }
            }
         });
      }
   }

   public static record SetType(BlockPos controller, LightType lightType, int operation, LightConfig config) implements ModPacket {
      public static final int APPLY = 0;
      public static final int ON = 1;
      public static final int OFF = 2;

      public void encode(FriendlyByteBuf buf) {
         buf.writeBlockPos(this.controller);
         buf.writeVarInt(this.lightType.ordinal());
         buf.writeVarInt(this.operation);
         this.config.write(buf);
      }

      public static ControllerPackets.SetType decode(FriendlyByteBuf buf) {
         return new ControllerPackets.SetType(buf.readBlockPos(), LightType.byId(buf.readVarInt()), buf.readVarInt(), LightConfig.read(buf));
      }

      public void handle(PacketContext ctx) {
         PacketValidation.blockEntity(ctx, this.controller, LightControllerBlockEntity.class, this.operation == 0 ? 100L : 250L).ifPresent((c) -> {
            switch (this.operation) {
               case 0:
                  LightGroupService.applyToType(c.getLevel(), this.controller, this.lightType, this.config);
                  break;
               case 1:
                  LightGroupService.setTypeOn(c.getLevel(), this.controller, this.lightType, true);
                  break;
               case 2:
                  LightGroupService.setTypeOn(c.getLevel(), this.controller, this.lightType, false);
            }

         });
      }
   }
}
