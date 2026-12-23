package com.djnightclub.registry;

import com.djnightclub.cocktail.Cocktail;
import com.djnightclub.item.AudioCableItem;
import com.djnightclub.item.CocktailItem;
import com.djnightclub.item.GlowStickItem;
import com.djnightclub.item.GuideBookItem;
import com.djnightclub.item.LightRemoteItem;
import com.djnightclub.platform.Platform;
import com.djnightclub.platform.Services;
import java.util.function.Supplier;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ArmorItem.Type;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.DyeableArmorItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;

public final class ModItems {
   public static final Platform.Registrar<Item> ITEMS = Services.platform().registrar(Registries.ITEM);
   public static final Supplier<Item> RGB_LED = ITEMS.register("rgb_led", () -> {
      return new Item(new Item.Properties());
   });
   public static final Supplier<Item> DJ_TABLE = blockItem("dj_table", ModBlocks.DJ_TABLE);
   public static final Supplier<Item> RGB_LAMP = blockItem("rgb_lamp", ModBlocks.RGB_LAMP);
   public static final Supplier<Item> LIGHT_PANEL = blockItem("light_panel", ModBlocks.LIGHT_PANEL);
   public static final Supplier<Item> DISCO_SPOTLIGHT = blockItem("disco_spotlight", ModBlocks.DISCO_SPOTLIGHT);
   public static final Supplier<Item> LIGHT_CONTROLLER = blockItem("light_controller", ModBlocks.LIGHT_CONTROLLER);
   public static final Supplier<Item> RGB_TORCH = ITEMS.register("rgb_torch", () -> {
      return new StandingAndWallBlockItem((Block)ModBlocks.RGB_TORCH.get(), (Block)ModBlocks.RGB_WALL_TORCH.get(), new Item.Properties(), Direction.DOWN);
   });
   public static final Supplier<Item> LASER = blockItem("laser", ModBlocks.LASER);
   public static final Supplier<Item> FLOOR_PAD = blockItem("floor_pad", ModBlocks.FLOOR_PAD);
   public static final Supplier<Item> DISCO_BALL = blockItem("disco_ball", ModBlocks.DISCO_BALL);
   public static final Supplier<Item> SMOKE_MACHINE = blockItem("smoke_machine", ModBlocks.SMOKE_MACHINE);
   public static final Supplier<Item> FLAME_MACHINE = blockItem("flame_machine", ModBlocks.FLAME_MACHINE);
   public static final Supplier<Item> CONFETTI_MACHINE = blockItem("confetti_machine", ModBlocks.CONFETTI_MACHINE);
   public static final Supplier<Item> PYRO_CONTROLLER = blockItem("pyro_controller", ModBlocks.PYRO_CONTROLLER);
   public static final Supplier<Item> TRUSS = blockItem("truss", ModBlocks.TRUSS);
   public static final Supplier<Item> DISCO_TILE = blockItem("disco_tile", ModBlocks.DISCO_TILE);
   public static final Supplier<Item> DISCO_TILE_CHECKER = blockItem("disco_tile_checker", ModBlocks.DISCO_TILE_CHECKER);
   public static final Supplier<Item> ACOUSTIC_PANEL = blockItem("acoustic_panel", ModBlocks.ACOUSTIC_PANEL);
   public static final Supplier<Item> ACOUSTIC_PANEL_SLAB = blockItem("acoustic_panel_slab", ModBlocks.ACOUSTIC_PANEL_SLAB);
   public static final Supplier<Item> ACOUSTIC_PANEL_STAIRS = blockItem("acoustic_panel_stairs", ModBlocks.ACOUSTIC_PANEL_STAIRS);
   public static final Supplier<Item> SPEAKER = blockItem("speaker", ModBlocks.SPEAKER);
   public static final Supplier<Item> ACOUSTIC_DOOR = ITEMS.register("acoustic_door", () -> {
      return new DoubleHighBlockItem((Block)ModBlocks.ACOUSTIC_DOOR.get(), new Item.Properties());
   });
   public static final Supplier<Item> STROBE = blockItem("strobe", ModBlocks.STROBE);
   public static final Supplier<Item> LED_BAR = blockItem("led_bar", ModBlocks.LED_BAR);
   public static final Supplier<Item> LED_SCREEN = blockItem("led_screen", ModBlocks.LED_SCREEN);
   public static final Supplier<Item> VIDEO_SCREEN = blockItem("video_screen", ModBlocks.VIDEO_SCREEN);
   public static final Supplier<Item> NEON_SIGN = blockItem("neon_sign", ModBlocks.NEON_SIGN);
   public static final Supplier<Item> WASH_LIGHT = blockItem("wash_light", ModBlocks.WASH_LIGHT);
   public static final Supplier<Item> BEAT_SENSOR = blockItem("beat_sensor", ModBlocks.BEAT_SENSOR);
   public static final Supplier<Item> SPARK_MACHINE = blockItem("spark_machine", ModBlocks.SPARK_MACHINE);
   public static final Supplier<Item> STREAMER_CANNON = blockItem("streamer_cannon", ModBlocks.STREAMER_CANNON);
   public static final Supplier<Item> BUBBLE_MACHINE = blockItem("bubble_machine", ModBlocks.BUBBLE_MACHINE);
   public static final Supplier<Item> FOAM_CANNON = blockItem("foam_cannon", ModBlocks.FOAM_CANNON);
   public static final Supplier<Item> CO2_JET = blockItem("co2_jet", ModBlocks.CO2_JET);
   public static final Supplier<Item> FIREWORK_LAUNCHER = blockItem("firework_launcher", ModBlocks.FIREWORK_LAUNCHER);
   public static final Supplier<Item> BAR_COUNTER = blockItem("bar_counter", ModBlocks.BAR_COUNTER);
   public static final Supplier<Item> BAR_STOOL = blockItem("bar_stool", ModBlocks.BAR_STOOL);
   public static final Supplier<Item> VIP_POST = blockItem("vip_post", ModBlocks.VIP_POST);
   public static final Supplier<Item> STAGE = blockItem("stage", ModBlocks.STAGE);
   public static final Supplier<Item> STAGE_BLOCK = blockItem("stage_block", ModBlocks.STAGE_BLOCK);
   public static final Supplier<Item> VIP_GATE = blockItem("vip_gate", ModBlocks.VIP_GATE);
   public static final Supplier<Item> SUBWOOFER = blockItem("subwoofer", ModBlocks.SUBWOOFER);
   public static final Supplier<Item> DJ_BOOTH = blockItem("dj_booth", ModBlocks.DJ_BOOTH);
   public static final Supplier<Item> LIGHT_REMOTE = ITEMS.register("light_remote", () -> {
      return new LightRemoteItem((new Item.Properties()).stacksTo(1));
   });
   public static final Supplier<Item> COCKTAIL_SHAKER = blockItem("cocktail_shaker", ModBlocks.COCKTAIL_SHAKER);
   public static final Supplier<Item> BLAZE_RUM = cocktailItem(Cocktail.BLAZE_RUM);
   public static final Supplier<Item> ENDER_MOJITO = cocktailItem(Cocktail.ENDER_MOJITO);
   public static final Supplier<Item> SLIME_SHOT = cocktailItem(Cocktail.SLIME_SHOT);
   public static final Supplier<Item> AUDIO_CABLE = ITEMS.register("audio_cable", () -> {
      return new AudioCableItem((new Item.Properties()).stacksTo(1));
   });
   public static final ArmorMaterial HEADPHONES_MATERIAL = new ArmorMaterial() {
      @Override
      public int getDurabilityForType(Type type) {
         return 77;
      }

      @Override
      public int getDefenseForType(Type type) {
         return 1;
      }

      @Override
      public int getEnchantmentValue() {
         return 15;
      }

      @Override
      public SoundEvent getEquipSound() {
         return SoundEvents.ARMOR_EQUIP_LEATHER;
      }

      @Override
      public Ingredient getRepairIngredient() {
         return Ingredient.of(new ItemLike[]{Items.LEATHER});
      }

      @Override
      public String getName() {
         return "dj_nightclub:headphones";
      }

      @Override
      public float getToughness() {
         return 0.0F;
      }

      @Override
      public float getKnockbackResistance() {
         return 0.0F;
      }
   };
   public static final int HEADPHONES_DEFAULT_COLOR = 15263980;
   public static final Supplier<Item> HEADPHONES = ITEMS.register("headphones", () -> {
      return new DyeableArmorItem(HEADPHONES_MATERIAL, Type.HELMET, (new Item.Properties()).durability(77)) {
         @Override
         public int getColor(ItemStack stack) {
            return getHeadphonesColor(stack);
         }
      };
   });
   public static final Supplier<Item> GLOW_STICK = ITEMS.register("glow_stick", () -> {
      return new GlowStickItem(new Item.Properties());
   });
   public static final Supplier<Item> DJ_MANUAL = ITEMS.register("dj_manual", () -> {
      return new GuideBookItem((new Item.Properties()).stacksTo(1));
   });
   public static final Supplier<Item> POLISHED_NIGHTCLUB = blockItem("polished_nightclub", ModBlocks.POLISHED_NIGHTCLUB);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_STAIRS = blockItem("polished_nightclub_stairs", ModBlocks.POLISHED_NIGHTCLUB_STAIRS);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_SLAB = blockItem("polished_nightclub_slab", ModBlocks.POLISHED_NIGHTCLUB_SLAB);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_WALL = blockItem("polished_nightclub_wall", ModBlocks.POLISHED_NIGHTCLUB_WALL);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_BRICKS = blockItem("polished_nightclub_bricks", ModBlocks.POLISHED_NIGHTCLUB_BRICKS);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_BRICK_STAIRS = blockItem("polished_nightclub_brick_stairs", ModBlocks.POLISHED_NIGHTCLUB_BRICK_STAIRS);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_BRICK_SLAB = blockItem("polished_nightclub_brick_slab", ModBlocks.POLISHED_NIGHTCLUB_BRICK_SLAB);
   public static final Supplier<Item> POLISHED_NIGHTCLUB_BRICK_WALL = blockItem("polished_nightclub_brick_wall", ModBlocks.POLISHED_NIGHTCLUB_BRICK_WALL);
   public static final Supplier<Item> DJ_BOOTH_SLAB = blockItem("dj_booth_slab", ModBlocks.DJ_BOOTH_SLAB);
   public static final Supplier<Item> VENTILATION_DUCT = blockItem("ventilation_duct", ModBlocks.VENTILATION_DUCT);
   public static final Supplier<Item> VENTILATION_DUCT_GRILLE = blockItem("ventilation_duct_grille", ModBlocks.VENTILATION_DUCT_GRILLE);
   public static final Supplier<Item> WALL_FAN = blockItem("wall_fan", ModBlocks.WALL_FAN);

   private ModItems() {
   }

   public static int getHeadphonesColor(ItemStack stack) {
      CompoundTag tag = stack.getTagElement("display");
      return tag != null && tag.contains("color", 99) ? tag.getInt("color") : HEADPHONES_DEFAULT_COLOR;
   }

   public static void setHeadphonesColor(ItemStack stack, int color) {
      stack.getOrCreateTagElement("display").putInt("color", color & 16777215);
   }

   private static Supplier<Item> cocktailItem(Cocktail c) {
      return ITEMS.register(c.id(), () -> {
         return new CocktailItem(c, (new Item.Properties()).stacksTo(16));
      });
   }

   public static Item cocktail(Cocktail c) {
      Item item;
      switch (c) {
         case BLAZE_RUM:
            item = (Item)BLAZE_RUM.get();
            break;
         case ENDER_MOJITO:
            item = (Item)ENDER_MOJITO.get();
            break;
         case SLIME_SHOT:
            item = (Item)SLIME_SHOT.get();
            break;
         default:
            throw new IllegalStateException();
      }

      return item;
   }

   private static Supplier<Item> blockItem(String name, Supplier<? extends Block> block) {
      return ITEMS.register(name, () -> {
         return new BlockItem((Block)block.get(), new Item.Properties());
      });
   }
}
