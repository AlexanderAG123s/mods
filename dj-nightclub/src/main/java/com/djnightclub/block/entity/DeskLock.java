package com.djnightclub.block.entity;

import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;

public final class DeskLock {
   public static final int OP_LEVEL = 2;
   private UUID owner;
   private String ownerName = "";
   private boolean locked;

   public boolean isLocked() {
      return this.locked;
   }

   public UUID owner() {
      return this.owner;
   }

   public String ownerName() {
      return this.ownerName;
   }

   public void setOwner(Player player) {
      this.owner = player.getUUID();
      this.ownerName = player.getGameProfile().getName();
   }

   public boolean canUse(Player player) {
      return !this.locked || this.isOwnerOrOp(player);
   }

   public boolean canChange(Player player) {
      return this.owner == null || this.isOwnerOrOp(player);
   }

   private boolean isOwnerOrOp(Player player) {
      return player.getUUID().equals(this.owner) || player.hasPermissions(2);
   }

   public void setLocked(boolean value, Player by) {
      if (this.owner == null) {
         this.setOwner(by);
      }

      this.locked = value;
   }

   public void save(CompoundTag tag) {
      CompoundTag compoundtag = new CompoundTag();
      if (this.owner != null) {
         compoundtag.putUUID("owner", this.owner);
      }

      compoundtag.putString("name", this.ownerName);
      compoundtag.putBoolean("locked", this.locked);
      tag.put("lock", compoundtag);
   }

   public void load(CompoundTag tag) {
      if (tag.contains("lock")) {
         CompoundTag compoundtag = tag.getCompound("lock");
         this.owner = compoundtag.hasUUID("owner") ? compoundtag.getUUID("owner") : null;
         this.ownerName = compoundtag.getString("name");
         if (this.ownerName.length() > 16) {
            this.ownerName = this.ownerName.substring(0, 16);
         }

         this.locked = compoundtag.getBoolean("locked") && this.owner != null;
      }
   }
}
