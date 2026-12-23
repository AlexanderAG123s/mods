package com.djnightclub.cocktail;

import com.djnightclub.network.DeformPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.registry.ModEffects;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public enum Cocktail {
   BLAZE_RUM(16742942, ModEffects.SWAY, List.of(() -> {
      return Items.BLAZE_POWDER;
   }, () -> {
      return Items.SUGAR_CANE;
   }, () -> {
      return Items.SUGAR;
   })),
   ENDER_MOJITO(11550975, ModEffects.STRETCH, List.of(() -> {
      return Items.CHORUS_FRUIT;
   }, () -> {
      return Items.ICE;
   }, () -> {
      return Items.SUGAR;
   })),
   SLIME_SHOT(8191824, ModEffects.BOUNCE, List.of(() -> {
      return Items.SLIME_BALL;
   }, () -> {
      return Items.GLOW_BERRIES;
   }, () -> {
      return Items.HONEY_BOTTLE;
   }));

   public static final int DANCE_TICKS = 400;
   public static final int TIPSY_TICKS = 1200;
   public final int color;
   public final Supplier<MobEffect> dance;
   public final List<Supplier<Item>> ingredients;

   private Cocktail(int color, Supplier<MobEffect> dance, List<Supplier<Item>> ingredients) {
      this.color = color;
      this.dance = dance;
      this.ingredients = ingredients;
   }

   public String id() {
      return this.name().toLowerCase(Locale.ROOT);
   }

   public static Cocktail match(List<Item> items) {
      for(Cocktail cocktail : values()) {
         List<Item> list = new ArrayList();

         for(Supplier<Item> supplier : cocktail.ingredients) {
            list.add((Item)supplier.get());
         }

         if (items.size() == list.size()) {
            List<Item> list1 = new ArrayList(items);
            boolean flag = true;

            for(Item item : list) {
               flag &= list1.remove(item);
            }

            if (flag) {
               return cocktail;
            }
         }
      }

      return null;
   }

   public static boolean isIngredient(Item item) {
      for(Cocktail cocktail : values()) {
         for(Supplier<Item> supplier : cocktail.ingredients) {
            if (supplier.get() == item) {
               return true;
            }
         }
      }

      return false;
   }

   public void drink(ServerPlayer p) {
      switch (this.ordinal()) {
         case 0:
            p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 600));
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 300));
            break;
         case 1:
            p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 300));
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 600));
            hop(p);
            break;
         case 2:
            p.addEffect(new MobEffectInstance(MobEffects.JUMP, 300, 1));
            p.addEffect(new MobEffectInstance(MobEffects.GLOWING, 300));
      }

      p.addEffect(new MobEffectInstance(ModEffects.holder(this.dance), 400));
      MobEffect holder = ModEffects.holder(ModEffects.TIPSY);
      MobEffectInstance mobeffectinstance = p.getEffect(holder);
      int i = mobeffectinstance == null ? 0 : Math.min(4, mobeffectinstance.getAmplifier() + 1);
      p.addEffect(new MobEffectInstance(holder, 1200, i));
      if (i >= 2) {
         p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 160));
         p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 120));
      }

      if (i >= 4) {
         p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 60));
         p.level().playSound((Player)null, p.blockPosition(), SoundEvents.PLAYER_BURP, SoundSource.PLAYERS, 1.0F, 0.8F);
      }

      broadcastDeform(p, this.ordinal(), 400, i);
   }

   private static void hop(ServerPlayer p) {
      for(int i = 0; i < 12; ++i) {
         Vec3 vec3 = p.position().add((p.getRandom().nextDouble() - 0.5D) * 6.0D, (double)(p.getRandom().nextInt(3) - 1), (p.getRandom().nextDouble() - 0.5D) * 6.0D);
         if (p.randomTeleport(vec3.x, vec3.y, vec3.z, true)) {
            p.level().playSound((Player)null, p.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 0.8F, 1.3F);
            return;
         }
      }

   }

   static void broadcastDeform(ServerPlayer p, int kind, int ticks, int tipsy) {
      DeformPacket deformpacket = new DeformPacket(p.getId(), kind, ticks, tipsy);
      Level level1 = p.level();
      if (level1 instanceof ServerLevel serverlevel) {
         for(ServerPlayer serverplayer : serverlevel.players()) {
            if (serverplayer == p || serverplayer.distanceToSqr(p) < 9216.0D) {
               ModNetwork.sendToPlayer(serverplayer, deformpacket);
            }
         }

      }
   }
}
