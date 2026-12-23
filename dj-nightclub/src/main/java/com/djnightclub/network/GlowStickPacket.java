package com.djnightclub.network;

import com.djnightclub.item.GlowStickItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public record GlowStickPacket(boolean offhand, int[] colors, int mode) implements ModPacket {
   public void encode(FriendlyByteBuf buf) {
      buf.writeBoolean(this.offhand);
      buf.writeVarInt(this.colors.length);

      for(int i : this.colors) {
         buf.writeInt(i);
      }

      buf.writeVarInt(this.mode);
   }

   public static GlowStickPacket decode(FriendlyByteBuf buf) {
      boolean flag = buf.readBoolean();
      int i = buf.readVarInt();
      if (i >= 1 && i <= 4) {
         int[] aint = new int[i];

         for(int j = 0; j < i; ++j) {
            aint[j] = buf.readInt();
         }

         return new GlowStickPacket(flag, aint, buf.readVarInt());
      } else {
         throw new IllegalArgumentException("Palo de luz: colores no v\u00e1lidos");
      }
   }

   public void handle(PacketContext ctx) {
      if (ctx.sender() != null && RateLimiter.allow(ctx.sender().getUUID(), "glow_stick", 100L)) {
         ItemStack itemstack = ctx.sender().getItemInHand(this.offhand ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
         if (itemstack.getItem() instanceof GlowStickItem) {
            GlowStickItem.apply(itemstack, this.colors, this.mode);
         }
      }
   }
}
