package com.djnightclub.client.audio;

import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.compat.WaterMedia;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.SourceType;
import com.djnightclub.dj.YouTubeLinks;
import com.djnightclub.network.DeckActionPacket;
import com.djnightclub.network.ModNetwork;
import java.net.URI;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;

final class YouTubeDecks {
   private static final long MAX_DRIFT_MS = 1200L;
   private static final float BOOST = 2.2F;
   private static final Map<YouTubeDecks.Key, YouTubeDecks.Entry> PLAYERS = new HashMap<>();
   private static final Map<YouTubeDecks.Key, String> DURATION_SENT = new HashMap<>();

   private YouTubeDecks() {
   }

   private static void reportDuration(DJTableBlockEntity table, int d, DeckState s, WaterMedia.Player p) {
      if (s.durationMs() <= 0L && !p.live()) {
         long i = p.duration();
         if (i > 0L) {
            YouTubeDecks.Key youtubedecks$key = new YouTubeDecks.Key(table.getBlockPos().immutable(), d);
            if (!s.trackId().equals(DURATION_SENT.get(youtubedecks$key))) {
               DURATION_SENT.put(youtubedecks$key, s.trackId());
               ModNetwork.sendToServer(new DeckActionPacket(table.getBlockPos(), d, DeckAction.SET_DURATION, s.trackId(), "", i));
            }
         }
      }
   }

   static void update(DJTableBlockEntity table, float gain, float gameVolume, long gameTime, boolean paused, Set<YouTubeDecks.Key> alive) {
      if (YtDlpAudio.available()) {
         return;
      }
      if (WaterMedia.available()) {
         for(int i = 0; i < 2; ++i) {
            DeckState deckstate = table.deck(i);
            if (deckstate.source() == SourceType.YOUTUBE && YouTubeLinks.isValidVideoId(deckstate.trackId())) {
               if (WaterMedia.canCapture()) {
                  WaterMediaStream watermediastream = WaterMediaStream.OPEN.get(new WaterMediaStream.Key(table.getBlockPos(), i));
                  if (watermediastream != null && watermediastream.videoId.equals(deckstate.trackId()) && watermediastream.player.ready()) {
                     boolean flag = deckstate.isPlaying() && !paused;
                     if (flag && !watermediastream.player.playing()) {
                        watermediastream.player.play();
                     } else if (!flag && watermediastream.player.playing()) {
                        watermediastream.player.pause();
                     }

                     if (flag && watermediastream.player.ended() && deckstate.positionMs(gameTime) < 2000L) {
                        watermediastream.seek(0L);
                     }

                     reportDuration(table, i, deckstate, watermediastream.player);
                  }
               } else {
                  YouTubeDecks.Key youtubedecks$key = new YouTubeDecks.Key(table.getBlockPos().immutable(), i);
                  YouTubeDecks.Entry youtubedecks$entry = PLAYERS.get(youtubedecks$key);
                  if (youtubedecks$entry != null && !youtubedecks$entry.videoId.equals(deckstate.trackId())) {
                     youtubedecks$entry.player.release();
                     PLAYERS.remove(youtubedecks$key);
                     youtubedecks$entry = null;
                  }

                  if (youtubedecks$entry == null) {
                     Optional<WaterMedia.Player> optional = WaterMedia.Player.open(URI.create(YouTubeLinks.watchUrl(deckstate.trackId())));
                     if (optional.isEmpty()) {
                        continue;
                     }

                     youtubedecks$entry = new YouTubeDecks.Entry(deckstate.trackId(), optional.get());
                     PLAYERS.put(youtubedecks$key, youtubedecks$entry);
                  }

                  alive.add(youtubedecks$key);
                  WaterMedia.Player watermedia$player = youtubedecks$entry.player;
                  if (watermedia$player.ready()) {
                     reportDuration(table, i, deckstate, watermedia$player);
                     boolean flag1 = deckstate.isPlaying() && !paused;
                     if (flag1 && !watermedia$player.playing()) {
                        watermedia$player.play();
                     } else if (!flag1 && watermedia$player.playing()) {
                        watermedia$player.pause();
                     }

                     float f = (float)Math.pow(10.0D, (double)((deckstate.channel().gain() - 0.5F) * 24.0F / 20.0F));
                     float f1 = deckstate.volume() * TableChannel.crossfadeGain(i, table.getCrossfader()) * table.getMaster() * gain * gameVolume * f * 2.2F;
                     TableChannel tablechannel = AudioEngine.get().getChannel(table.getBlockPos());
                     if (tablechannel != null) {
                        f1 *= 1.0F - 0.8F * Math.max(0.0F, Math.min(1.0F, tablechannel.occlusion()));
                     }

                     int j = Math.round(Math.max(0.0F, Math.min(2.0F, f1)) * 100.0F);
                     if (j != youtubedecks$entry.volume) {
                        watermedia$player.setVolume(j);
                        youtubedecks$entry.volume = j;
                     }

                     if (flag1 && deckstate.hasLoop() && !watermedia$player.live() && watermedia$player.seekable() && watermedia$player.time() >= deckstate.loopEndMs()) {
                        watermedia$player.seekTo(deckstate.loopStartMs());
                     } else {
                        boolean flag2 = youtubedecks$entry.revision != deckstate.revision();
                        youtubedecks$entry.revision = deckstate.revision();
                        if ((flag2 || ++youtubedecks$entry.checkCounter % 20 == 0) && !watermedia$player.live()) {
                           long k = deckstate.positionMs(gameTime);
                           if (Math.abs(watermedia$player.time() - k) > 1200L || flag1 && watermedia$player.ended()) {
                              if (!watermedia$player.ended() && watermedia$player.seekable()) {
                                 watermedia$player.seekTo(k);
                              } else if (watermedia$player.ended() || k < 2000L) {
                                 watermedia$player.start(URI.create(YouTubeLinks.watchUrl(youtubedecks$entry.videoId)));
                                 youtubedecks$entry.volume = -1;
                                 if (k > 1000L) {
                                    watermedia$player.seekTo(k);
                                 }
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

      }
   }

   static Set<YouTubeDecks.Key> newAliveSet() {
      return new HashSet<>();
   }

   static void releaseExcept(Set<YouTubeDecks.Key> alive) {
      Iterator<Map.Entry<YouTubeDecks.Key, YouTubeDecks.Entry>> iterator = PLAYERS.entrySet().iterator();

      while(iterator.hasNext()) {
         Map.Entry<YouTubeDecks.Key, YouTubeDecks.Entry> entry = iterator.next();
         if (!alive.contains(entry.getKey())) {
            (entry.getValue()).player.release();
            iterator.remove();
         }
      }

   }

   static void releaseAll() {
      releaseExcept(Set.of());
   }

   private static final class Entry {
      final String videoId;
      final WaterMedia.Player player;
      int volume = -1;
      int checkCounter;
      int revision = Integer.MIN_VALUE;

      Entry(String videoId, WaterMedia.Player player) {
         this.videoId = videoId;
         this.player = player;
      }
   }

   static record Key(BlockPos pos, int deck) {
   }
}
