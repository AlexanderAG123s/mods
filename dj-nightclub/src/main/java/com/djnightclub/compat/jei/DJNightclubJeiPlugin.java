package com.djnightclub.compat.jei;

import com.djnightclub.DJNightclub;
import com.djnightclub.client.gui.GuideScreen;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

@JeiPlugin
public class DJNightclubJeiPlugin implements IModPlugin {
   private static IJeiRuntime runtime;

   public ResourceLocation getPluginUid() {
      return DJNightclub.id("jei");
   }

   public void onRuntimeAvailable(IJeiRuntime jeiRuntime) {
      runtime = jeiRuntime;
   }

   public void onRuntimeUnavailable() {
      runtime = null;
   }

   public static boolean showInfoForTest() {
      if (runtime == null) {
         return false;
      } else {
         runtime.getRecipesGui().showTypes(List.of(RecipeTypes.INFORMATION));
         return true;
      }
   }

   public void registerRecipes(IRecipeRegistration registration) {
      GuideScreen.itemInfoKeys().forEach((item, key) -> {
         registration.addIngredientInfo(new ItemStack(item), VanillaTypes.ITEM_STACK, new Component[]{GuideScreen.plainInfo(key)});
      });
   }
}
