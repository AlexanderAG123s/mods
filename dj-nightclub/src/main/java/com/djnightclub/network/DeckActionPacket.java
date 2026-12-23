package com.djnightclub.network;

import com.djnightclub.advancement.ModAdvancements;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.CueMemory;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.RepeatMode;
import com.djnightclub.dj.TrackIds;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.share.ShareServer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

public record DeckActionPacket(BlockPos pos, int deck, DeckAction action, String text, String extra, long number) implements ModPacket {
   private static final int MAX_TEXT = 1000;

   public static DeckActionPacket simple(BlockPos pos, int deck, DeckAction action) {
      return new DeckActionPacket(pos, deck, action, "", "", 0L);
   }

   public void encode(FriendlyByteBuf buf) {
      buf.writeBlockPos(this.pos);
      buf.writeVarInt(this.deck);
      buf.writeVarInt(this.action.ordinal());
      buf.writeUtf(this.text, 1000);
      buf.writeUtf(this.extra, 1000);
      buf.writeVarLong(this.number);
   }

   public static DeckActionPacket decode(FriendlyByteBuf buf) {
      return new DeckActionPacket(buf.readBlockPos(), buf.readVarInt(), DeckAction.byId(buf.readVarInt()), buf.readUtf(1000), buf.readUtf(1000), buf.readVarLong());
   }

   private static long parseMs(String s) {
      try {
         return Math.max(0L, Long.parseLong(s.strip()));
      } catch (NumberFormatException numberformatexception) {
         return -1L;
      }
   }

   public void handle(PacketContext ctx) {
      if (this.deck >= 0 && this.deck < 2) {
         PacketValidation.blockEntity(ctx, this.pos, DJTableBlockEntity.class).ifPresent((table) -> {
            long i = table.getLevel().getGameTime();
            DeckState deckstate = table.deck(this.deck);
            switch (this.action) {
               case PLAY:
                  deckstate.play(i);
                  break;
               case PAUSE:
                  deckstate.pause(i);
                  break;
               case STOP:
                  deckstate.stop();
                  break;
               case SEEK:
                  deckstate.seek(Math.max(0L, this.number), i);
                  break;
               case EJECT:
                  deckstate.eject();
                  break;
               case LOAD_LOCAL:
                  if (!TrackIds.isValid(this.text)) {
                     return;
                  }

                  deckstate.loadLocal(this.text, Math.max(0L, Math.min(this.number, 86400000L)), this.extra);
                  table.noteLoaded(this.deck);
                  CueMemory.restore(table.getLevel().getServer(), deckstate);
                  if (ctx.sender() != null) {
                     ShareServer.onLoadLocal(ctx.sender(), table, deckstate);
                  }

                  if (ctx.sender() != null) {
                     ModAdvancements.award(ctx.sender(), "first_track");
                  }
                  break;
               case SET_TEMPO:
                  deckstate.setTempo((float)this.number / 10000.0F, i);
                  break;
               case LOOP:
                  if (this.number <= 0L) {
                     deckstate.clearLoop(i);
                  } else {
                     deckstate.setLoop(parseMs(this.extra), this.number, i);
                  }
                  break;
               case SET_REPEAT:
                  deckstate.setRepeat(RepeatMode.byId((int)this.number));
                  break;
               case SET_AUTONEXT:
                  deckstate.setAutoNext(this.number != 0L);
                  break;
               case SET_DURATION:
                  if (this.text.equals(deckstate.trackId())) {
                     deckstate.setDuration(this.number);
                  }
                  break;
               case CUE_SET:
                  deckstate.setCue((int)this.number, i);
                  CueMemory.remember(table.getLevel().getServer(), deckstate);
                  break;
               case CUE_CLEAR:
                  deckstate.clearCue((int)this.number);
                  CueMemory.remember(table.getLevel().getServer(), deckstate);
                  break;
               case CUE_JUMP:
                  deckstate.jumpToCue((int)this.number, i);
                  break;
               case BEAT_GRID:
                  if (this.text.equals(deckstate.trackId())) {
                     deckstate.setBeatGrid((float)this.number / 100.0F, parseMs(this.extra));
                  }
                  break;
               case LOAD_URL:
                  if (!DJNightclubConfig.ALLOW_URL_AUDIO.get() || !AudioUrls.isValid(this.text)) {
                     return;
                  }

                  deckstate.loadUrl(this.text, this.extra, Math.min(this.number, 86400000L), this.number < 0L);
                  table.noteLoaded(this.deck);
                  CueMemory.restore(table.getLevel().getServer(), deckstate);
                  if (ctx.sender() != null) {
                     ModAdvancements.award(ctx.sender(), "first_track");
                  }
                  break;
               case LOAD_YOUTUBE:
                  if (!YouTubeLinks.isValidVideoId(this.text)) {
                     return;
                  }

                  deckstate.loadYouTube(this.text, this.extra);
                  table.noteLoaded(this.deck);
                  CueMemory.restore(table.getLevel().getServer(), deckstate);
                  if (ctx.sender() != null) {
                     ModAdvancements.award(ctx.sender(), "first_track");
                  }
            }

            table.commit();
         });
      }
   }
}
