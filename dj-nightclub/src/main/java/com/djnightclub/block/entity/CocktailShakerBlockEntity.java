package com.djnightclub.block.entity;

import com.djnightclub.cocktail.Cocktail;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.registry.ModBlockEntities;
import com.djnightclub.registry.ModItems;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

public class CocktailShakerBlockEntity extends SyncedBlockEntity {
   public static final int MAX_INGREDIENTS = 3;
   public static final int SHAKE_TICKS = 30;
   private final List<Item> ingredients = new ArrayList();
   private int shaking;
   private Cocktail pending;
   private UUID forPlayer;
   public long clientShakeUntil;

   public CocktailShakerBlockEntity(BlockPos pos, BlockState state) {
      super((BlockEntityType)ModBlockEntities.COCKTAIL_SHAKER.get(), pos, state);
   }

   public List<Item> ingredients() {
      return List.copyOf(this.ingredients);
   }

   public int shaking() {
      return this.shaking;
   }

   public void use(Player player, InteractionHand hand, ItemStack stack) {
      if (this.shaking <= 0) {
         if (stack.is(Items.GLASS_BOTTLE)) {
            Cocktail cocktail = Cocktail.match(this.ingredients);
            if (cocktail == null) {
               tell(player, this.ingredients.isEmpty() ? "dj_nightclub.shaker.empty" : "dj_nightclub.shaker.no_cocktail", ChatFormatting.GOLD);
            } else {
               if (!player.getAbilities().instabuild) {
                  stack.shrink(1);
               }

               this.pending = cocktail;
               this.forPlayer = player.getUUID();
               this.shaking = 30;
               this.ingredients.clear();
               this.level.playSound((Player)null, this.worldPosition, SoundEvents.BREWING_STAND_BREW, SoundSource.BLOCKS, 0.8F, 1.5F);
               this.sync();
            }
         } else if (!Cocktail.isIngredient(stack.getItem())) {
            tell(player, "dj_nightclub.shaker.not_ingredient", ChatFormatting.GOLD);
         } else if (this.ingredients.size() >= 3) {
            tell(player, "dj_nightclub.shaker.full", ChatFormatting.GOLD);
         } else {
            this.ingredients.add(stack.getItem());
            if (!player.getAbilities().instabuild) {
               ItemStack itemstack = stack.getCraftingRemainingItem();
               stack.shrink(1);
               if (!itemstack.isEmpty() && !player.getInventory().add(itemstack)) {
                  player.drop(itemstack, false);
               }
            }

            this.level.playSound((Player)null, this.worldPosition, SoundEvents.BOTTLE_FILL, SoundSource.BLOCKS, 0.6F, 1.2F + (float)this.ingredients.size() * 0.1F);
            this.sync();
         }
      }
   }

   public void useEmpty(Player player) {
      if (this.shaking <= 0 && player.isShiftKeyDown() && !this.ingredients.isEmpty()) {
         for(Item item : this.ingredients) {
            ItemStack itemstack = new ItemStack(item);
            if (!player.getInventory().add(itemstack)) {
               player.drop(itemstack, false);
            }
         }

         this.ingredients.clear();
         this.level.playSound((Player)null, this.worldPosition, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.6F, 1.0F);
         this.sync();
      } else {
         if (!this.ingredients.isEmpty() && this.shaking == 0) {
            tell(player, "dj_nightclub.shaker.hint", ChatFormatting.GRAY);
         }

      }
   }

   public static void serverTick(Level level, BlockPos pos, BlockState state, CocktailShakerBlockEntity be) {
      if (be.shaking > 0) {
         --be.shaking;
         if (be.shaking % 6 == 0) {
            level.playSound((Player)null, pos, SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 0.5F, 1.6F + level.random.nextFloat() * 0.3F);
         }

         if (be.shaking <= 0) {
            Cocktail cocktail = be.pending;
            be.pending = null;
            if (cocktail != null) {
               ItemStack itemstack = new ItemStack(ModItems.cocktail(cocktail));
               Player player = be.forPlayer == null ? null : level.getPlayerByUUID(be.forPlayer);
               if (player != null && SubLevels.distSq(player.level(), player.position(), pos.getCenter()) < 64.0D && player.getInventory().add(itemstack)) {
                  level.playSound((Player)null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 1.4F);
               } else {
                  Containers.dropItemStack(level, (double)pos.getX() + 0.5D, (double)(pos.getY() + 1), (double)pos.getZ() + 0.5D, itemstack);
               }

               level.playSound((Player)null, pos, SoundEvents.BOTTLE_FILL_DRAGONBREATH, SoundSource.BLOCKS, 0.7F, 1.3F);
               if (level instanceof ServerLevel) {
                  ServerLevel serverlevel = (ServerLevel)level;
                  serverlevel.sendParticles(ParticleTypes.HAPPY_VILLAGER, (double)pos.getX() + 0.5D, (double)pos.getY() + 1.0D, (double)pos.getZ() + 0.5D, 6, 0.25D, 0.2D, 0.25D, 0.0D);
               }
            }

            be.forPlayer = null;
            be.sync();
         }
      }
   }

   public void dropContents() {
      if (this.level != null) {
         for(Item item : this.ingredients) {
            Containers.dropItemStack(this.level, (double)this.worldPosition.getX() + 0.5D, (double)this.worldPosition.getY() + 0.8D, (double)this.worldPosition.getZ() + 0.5D, new ItemStack(item));
         }

         if (this.pending != null) {
            Containers.dropItemStack(this.level, (double)this.worldPosition.getX() + 0.5D, (double)this.worldPosition.getY() + 0.8D, (double)this.worldPosition.getZ() + 0.5D, new ItemStack(ModItems.cocktail(this.pending)));
         }

         this.ingredients.clear();
         this.pending = null;
      }
   }

   private static void tell(Player p, String key, ChatFormatting color) {
      p.displayClientMessage(Component.translatable(key).withStyle(color), true);
   }

   protected void saveAdditional(CompoundTag tag) {
      super.saveAdditional(tag);
      ListTag listtag = new ListTag();

      for(Item item : this.ingredients) {
         listtag.add(StringTag.valueOf(BuiltInRegistries.ITEM.getKey(item).toString()));
      }

      tag.put("Ingredients", listtag);
      tag.putInt("Shaking", this.shaking);
      if (this.pending != null) {
         tag.putString("Pending", this.pending.id());
      }

   }

   public void load(CompoundTag tag) {
      super.load(tag);
      this.ingredients.clear();
      ListTag listtag = tag.getList("Ingredients", 8);

      for(int i = 0; i < listtag.size() && this.ingredients.size() < 3; ++i) {
         ResourceLocation resourcelocation = ResourceLocation.tryParse(listtag.getString(i));
         if (resourcelocation != null) {
            BuiltInRegistries.ITEM.getOptional(resourcelocation).ifPresent(this.ingredients::add);
         }
      }

      this.shaking = Math.max(0, Math.min(30, tag.getInt("Shaking")));
      if (this.level != null && this.level.isClientSide) {
         this.clientShakeUntil = this.shaking > 0 ? this.level.getGameTime() + (long)this.shaking : 0L;
      }

      this.pending = null;
      if (tag.contains("Pending")) {
         for(Cocktail cocktail : Cocktail.values()) {
            if (cocktail.id().equals(tag.getString("Pending"))) {
               this.pending = cocktail;
            }
         }
      }

   }
}
