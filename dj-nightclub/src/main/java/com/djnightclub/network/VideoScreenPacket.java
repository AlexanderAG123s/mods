package com.djnightclub.network;

import com.djnightclub.block.entity.VideoScreenBlockEntity;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.screen.ScreenContent;
import com.djnightclub.share.ShareServer;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public record VideoScreenPacket(BlockPos pos, CompoundTag content, int countdownSeconds, boolean restartSlides) implements ModPacket {
   private static final int MAX_BYTES = 32768;

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeNbt(this.content);
      buf.writeVarInt(this.countdownSeconds);
      buf.writeBoolean(this.restartSlides);
   }

   public static VideoScreenPacket decode(FriendlyByteBuf buf) {
      BlockPos blockpos = buf.readBlockPos();
      if (buf.readableBytes() > 32768) {
         throw new IllegalArgumentException("Pantalla: demasiados datos");
      } else {
         CompoundTag compoundtag = buf.readNbt();
         return new VideoScreenPacket(blockpos, compoundtag == null ? new CompoundTag() : compoundtag, buf.readVarInt(), buf.readBoolean());
      }
   }

   public void handle(PacketContext ctx) {
      PacketValidation.blockEntity(ctx, this.pos, VideoScreenBlockEntity.class, 100L).ifPresent((screen) -> {
         ScreenContent screencontent = screen.groupContent();
         ScreenContent screencontent1 = ScreenContent.load(this.content);
         long i = screen.getLevel().getGameTime();
         ScreenContent.Builder screencontent$builder = screencontent1.edit();
         if (!DJNightclubConfig.SCREEN_ALLOW_IMAGES.get()) {
            if (screencontent1.mode().media()) {
               screencontent$builder.mode(ScreenContent.Mode.TEXT);
            }

            screencontent$builder.images(List.of()).folder("", List.of()).video((ScreenContent.Image)null);
         }

         screencontent$builder.countdownEnd(this.countdownSeconds >= 0 ? i + (long)Math.min(this.countdownSeconds, 86400) * 20L : screencontent.countdownEnd());
         boolean flag = !Objects.equals(screencontent$builder.video, screencontent.video()) || !screencontent$builder.images.equals(screencontent.images()) || !screencontent$builder.folderItems.equals(screencontent.folderItems()) || screencontent$builder.shuffle != screencontent.shuffle() || screencontent$builder.mode != screencontent.mode();
         if (!this.restartSlides && !flag) {
            screencontent$builder.slideStart(screencontent.slideStart());
            if (screencontent1.paused() && !screencontent.paused()) {
               screencontent$builder.pausedAt(screencontent.videoPositionMs(i)).pauseOffset(screencontent.pauseOffset());
            } else if (!screencontent1.paused() && screencontent.paused()) {
               screencontent$builder.pauseOffset(Math.max(0L, (i - screencontent.slideStart()) * 50L - screencontent.pausedAt())).pausedAt(0L);
            } else {
               screencontent$builder.pausedAt(screencontent.pausedAt()).pauseOffset(screencontent.pauseOffset());
            }
         } else {
            screencontent$builder.slideStart(i).pauseOffset(0L).pausedAt(0L).paused(screencontent1.paused() && !flag);
         }

         ScreenContent screencontent2 = screencontent$builder.build();
         screen.applyToGroup(screencontent2);
         if (ctx.sender() != null) {
            Set<ScreenContent.Image> set = new HashSet<>(screencontent.images());
            set.addAll(screencontent.folderItems());
            if (screencontent.video() != null) {
               set.add(screencontent.video());
            }

            List<ScreenContent.Image> list = new ArrayList<>(screencontent2.images());
            list.addAll(screencontent2.folderItems());
            if (screencontent2.video() != null) {
               list.add(screencontent2.video());
            }

            for(ScreenContent.Image screencontent$image : list) {
               if (!screencontent$image.url() && !screencontent$image.hash().isEmpty() && !set.contains(screencontent$image)) {
                  ShareServer.onPadAssigned(ctx.sender(), screencontent$image.hash());
               }
            }
         }

      });
   }
}
