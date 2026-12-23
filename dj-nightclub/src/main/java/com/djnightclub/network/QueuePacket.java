package com.djnightclub.network;

import com.djnightclub.advancement.ModAdvancements;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.QueueEntry;
import com.djnightclub.dj.QueueMode;
import com.djnightclub.dj.SourceType;
import com.djnightclub.share.ShareServer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record QueuePacket(BlockPos pos, QueuePacket.Op op, int index, int arg, boolean play, List<QueueEntry> entries) implements ModPacket {
   public static final int MAX_ENTRIES = 50;

   public static QueuePacket simple(BlockPos pos, QueuePacket.Op op, int index, int arg) {
      return new QueuePacket(pos, op, index, arg, false, List.of());
   }

   public static QueuePacket add(BlockPos pos, List<QueueEntry> entries) {
      return new QueuePacket(pos, QueuePacket.Op.ADD, 0, 0, false, entries);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeVarInt(this.op.ordinal());
      buf.writeVarInt(this.index);
      buf.writeVarInt(this.arg);
      buf.writeBoolean(this.play);
      int i = Math.min(this.entries.size(), 50);
      buf.writeVarInt(i);

      for(int j = 0; j < i; ++j) {
         this.entries.get(j).write(buf);
      }

   }

   public static QueuePacket decode(FriendlyByteBuf buf) {
      BlockPos blockpos = buf.readBlockPos();
      int i = buf.readVarInt();
      QueuePacket.Op queuepacket$op = i >= 0 && i < QueuePacket.Op.values().length ? QueuePacket.Op.values()[i] : QueuePacket.Op.CLEAR;
      int j = buf.readVarInt();
      int k = buf.readVarInt();
      boolean flag = buf.readBoolean();
      int l = buf.readVarInt();
      if (l >= 0 && l <= 50) {
         List<QueueEntry> list = new ArrayList<>();

         for(int i1 = 0; i1 < l; ++i1) {
            QueueEntry.read(buf).ifPresent(list::add);
         }

         return new QueuePacket(blockpos, queuepacket$op, j, k, flag, list);
      } else {
         throw new IllegalArgumentException("Demasiadas canciones: " + l);
      }
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class, this.op == QueuePacket.Op.ADD ? 100L : 60L).ifPresent((table) -> {
         long i = table.getLevel().getGameTime();
         switch (this.op.ordinal()) {
            case 0:
               List<QueueEntry> list = this.entries.stream().filter((ex) -> {
                  return ex.source() != SourceType.URL || DJNightclubConfig.ALLOW_URL_AUDIO.get();
               }).toList();
               table.queueAdd(list);
               if (ctx.sender() != null) {
                  for(QueueEntry queueentry : list) {
                     if (!queueentry.hash().isEmpty()) {
                        ShareServer.onPadAssigned(ctx.sender(), queueentry.hash());
                     }
                  }
               }
               break;
            case 1:
               table.queueRemove(this.index);
               break;
            case 2:
               table.queueMove(this.index, this.arg);
               break;
            case 3:
               table.queueClear();
               break;
            case 4:
               if (table.loadNextFromQueue(this.arg, this.play, i) && ctx.sender() != null) {
                  ModAdvancements.award(ctx.sender(), "first_track");
               }
               break;
            case 5:
               table.setQueueMode(QueueMode.byId(this.arg));
               break;
            case 6:
               table.queueRestart();
               break;
            case 7:
               table.queueMarkPlayed(this.index);
         }

         table.commit();
      });
   }

   public static enum Op {
      ADD,
      REMOVE,
      MOVE,
      CLEAR,
      LOAD_NEXT,
      SET_MODE,
      RESTART,
      MARK_PLAYED;
   }
}
