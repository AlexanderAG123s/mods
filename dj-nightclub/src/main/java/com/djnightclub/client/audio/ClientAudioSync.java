package com.djnightclub.client.audio;

import com.djnightclub.block.entity.ClientTrackedBlockEntities;
import com.djnightclub.block.entity.DJTableBlockEntity;
import com.djnightclub.block.entity.SpeakerBlockEntity;
import com.djnightclub.client.external.TrustedHosts;
import com.djnightclub.client.external.UrlAudio;
import com.djnightclub.client.library.MusicLibrary;
import com.djnightclub.client.share.ShareClient;
import com.djnightclub.compat.SubLevels;
import com.djnightclub.compat.WaterMedia;
import com.djnightclub.config.DJNightclubConfig;
import com.djnightclub.dj.AudioUrls;
import com.djnightclub.dj.DeckAction;
import com.djnightclub.dj.DeckState;
import com.djnightclub.dj.PlayState;
import com.djnightclub.dj.SourceType;
import com.djnightclub.network.DeckActionPacket;
import com.djnightclub.network.ModNetwork;
import com.djnightclub.share.SharedTracks;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

public final class ClientAudioSync {
   private static final long DRIFT_TOLERANCE_MS = 1500L;
   public static final String URL_PREFIX = "url:";
   public static final String SHARE_WAITING = "share-waiting";
   public static final String SHARE_DOWNLOADING = "share-downloading";
   static final String YOUTUBE_PREFIX = "youtube:";
   public static final String UNTRUSTED = "untrusted:";
   private static int driftCheckCounter;
   private static volatile int serverTableDistance = -1;
   private static volatile int serverSpeakerDistance = -1;
   private static volatile int serverMaxTables = -1;

   private ClientAudioSync() {
   }

   private static boolean hasAudio(DeckState s) {
      return s.isPlayable() || s.source() == SourceType.YOUTUBE && (YtDlpAudio.available() || WaterMedia.canCapture());
   }

   public static void tick() {
      Minecraft minecraft = Minecraft.getInstance();
      AudioEngine audioengine = AudioEngine.get();
      if (minecraft.level != null && minecraft.player != null) {
         audioengine.setGamePaused(minecraft.isPaused());
         long i = minecraft.level.getGameTime();
         Vec3 vec3 = minecraft.player.getEyePosition();
         float f = minecraft.options.getSoundSourceVolume(SoundSource.MASTER) * minecraft.options.getSoundSourceVolume(SoundSource.RECORDS);
         boolean flag = ++driftCheckCounter % 20 == 0;
         Set<BlockPos> set = new HashSet();
         Set<YouTubeDecks.Key> set1 = YouTubeDecks.newAliveSet();
         List<DJTableBlockEntity> list = new ArrayList<>();
         Map<DJTableBlockEntity, ClientAudioSync.Source> map = new HashMap<>();

         for(DJTableBlockEntity djtableblockentity : ClientTrackedBlockEntities.tables()) {
            if (!djtableblockentity.isRemoved() && djtableblockentity.getLevel() == minecraft.level) {
               BlockPos blockpos = djtableblockentity.getBlockPos();
               ClientAudioSync.Source clientaudiosync$source = bestSource(blockpos);
               if (clientaudiosync$source.dist() <= clientaudiosync$source.max() + 8.0D) {
                  YouTubeDecks.update(djtableblockentity, clientaudiosync$source.gain(), f, i, minecraft.isPaused(), set1);
               }

               boolean flag1 = hasAudio(djtableblockentity.deck(0)) || hasAudio(djtableblockentity.deck(1));
               TableChannel tablechannel = audioengine.getChannel(blockpos);
               boolean flag2 = tablechannel != null && tablechannel.hasPads();
               if (!(clientaudiosync$source.dist() > clientaudiosync$source.max() + 8.0D) && (flag1 || flag2)) {
                  list.add(djtableblockentity);
                  map.put(djtableblockentity, clientaudiosync$source);
               }
            }
         }

         list.sort(Comparator.comparingDouble((t) -> {
            return (double)(-map.get(t).gain());
         }));
         int j = maxTables(minecraft);

         for(DJTableBlockEntity djtableblockentity1 : list.subList(0, Math.min(j, list.size()))) {
            BlockPos blockpos1 = djtableblockentity1.getBlockPos();
            ClientAudioSync.Source clientaudiosync$source1 = map.get(djtableblockentity1);
            set.add(blockpos1);
            TableChannel tablechannel2 = audioengine.channel(blockpos1);
            tablechannel2.volumeA = djtableblockentity1.deck(0).volume();
            tablechannel2.volumeB = djtableblockentity1.deck(1).volume();
            tablechannel2.crossfader = djtableblockentity1.getCrossfader();
            tablechannel2.master = djtableblockentity1.getMaster();
            tablechannel2.gameVolume = f;
            tablechannel2.cueGain = 0.9F * f;
            tablechannel2.distanceGain = clientaudiosync$source1.gain();
            tablechannel2.source = clientaudiosync$source1.pos();

            for(int k = 0; k < 2; ++k) {
               tablechannel2.decks[k].dsp.setSettings(djtableblockentity1.deck(k).channel());
               tablechannel2.decks[k].tempo = djtableblockentity1.deck(k).isLive() ? 1.0F : djtableblockentity1.deck(k).tempo();
               tablechannel2.decks[k].loopStartMs = djtableblockentity1.deck(k).loopStartMs();
               tablechannel2.decks[k].loopEndMs = djtableblockentity1.deck(k).hasLoop() ? djtableblockentity1.deck(k).loopEndMs() : 0L;
               syncDeck(audioengine, tablechannel2, k, djtableblockentity1.deck(k), i, flag);
            }
         }

         for(TableChannel tablechannel1 : audioengine.channels()) {
            if (!set.contains(tablechannel1.pos())) {
               audioengine.release(tablechannel1.pos());
            }
         }

         YouTubeDecks.releaseExcept(set1);
      } else {
         audioengine.releaseAll();
         YouTubeDecks.releaseAll();
      }
   }

   static float distanceGain(double dist, double full, double max) {
      float f = (float)Mth.clamp((dist - full) / (max - full), 0.0D, 1.0D);
      return (1.0F - f) * (1.0F - f);
   }

   public static float distanceGainTo(BlockPos pos) {
      return Minecraft.getInstance().player == null ? 0.0F : bestSource(pos).gain();
   }

   public static ClientAudioSync.Source bestSource(BlockPos table) {
      Minecraft minecraft = Minecraft.getInstance();
      double d0 = tableDistance(minecraft);
      double d1 = Math.min(DJNightclubConfig.AUDIO_FULL_VOLUME_RADIUS.get(), d0 - 1.0D);
      double d2 = speakerDistance(minecraft);
      if (minecraft.player != null && minecraft.level != null) {
         Vec3 vec3 = minecraft.player.getEyePosition();
         double d3 = Math.sqrt(vec3.distanceToSqr(SubLevels.toWorld(minecraft.level, table)));
         ClientAudioSync.Source clientaudiosync$source = new ClientAudioSync.Source(table, distanceGain(d3, d1, d0), d3, d0);

         for(SpeakerBlockEntity speakerblockentity : ClientTrackedBlockEntities.speakers()) {
            if (!speakerblockentity.isRemoved() && speakerblockentity.getLevel() == minecraft.level && table.equals(speakerblockentity.table())) {
               double d4 = d2 * (double)speakerblockentity.reach();
               double d5 = Math.min(d1 * (double)speakerblockentity.reach(), d4 - 1.0D);
               double d6 = Math.sqrt(vec3.distanceToSqr(SubLevels.toWorld(minecraft.level, speakerblockentity.getBlockPos())));
               float f = distanceGain(d6, d5, d4);
               if (f > clientaudiosync$source.gain() || f == clientaudiosync$source.gain() && d6 < clientaudiosync$source.dist()) {
                  clientaudiosync$source = new ClientAudioSync.Source(speakerblockentity.getBlockPos(), f, d6, d4);
               }
            }
         }

         return clientaudiosync$source;
      } else {
         return new ClientAudioSync.Source(table, 0.0F, Double.MAX_VALUE, d0);
      }
   }

   public static void setServerDistances(int table, int speaker, int maxTables) {
      serverTableDistance = table;
      serverSpeakerDistance = speaker;
      serverMaxTables = maxTables;
   }

   private static int maxTables(Minecraft mc) {
      return mc.getSingleplayerServer() == null && serverMaxTables >= 0 ? serverMaxTables : DJNightclubConfig.MAX_AUDIBLE_TABLES.get();
   }

   private static double tableDistance(Minecraft mc) {
      return mc.getSingleplayerServer() == null && serverTableDistance >= 0 ? (double)serverTableDistance : (double)DJNightclubConfig.TABLE_AUDIO_DISTANCE.get().intValue();
   }

   private static double speakerDistance(Minecraft mc) {
      return mc.getSingleplayerServer() == null && serverSpeakerDistance >= 0 ? (double)serverSpeakerDistance : (double)DJNightclubConfig.SPEAKER_AUDIO_DISTANCE.get().intValue();
   }

   private static void syncDeck(AudioEngine engine, TableChannel ch, int d, DeckState state, long gameTime, boolean checkDrift) {
      String s5;
      switch (state.source()) {
         case LOCAL_FILE:
            s5 = state.trackId();
            break;
         case URL:
            s5 = "url:" + state.trackId();
            break;
         case YOUTUBE:
            s5 = (YtDlpAudio.available() || WaterMedia.canCapture()) ? "youtube:" + state.trackId() : "";
            break;
         default:
            s5 = "";
      }

      String s = s5;
      if (s.equals(ch.requestedTrack[d]) && state.source() == SourceType.LOCAL_FILE) {
         String s1 = ch.status(d).error();
         if (!s1.equals("share-downloading") && !s1.equals("share-waiting") || !SharedTracks.find(state.hash()).isPresent() && (!s1.equals("share-waiting") || !state.isShared())) {
            if (s1.equals("share-downloading")) {
               ShareClient.request(state.hash());
            }
         } else {
            ch.requestedTrack[d] = "";
         }
      }

      if (s.equals(ch.requestedTrack[d]) && state.source() == SourceType.URL && ch.status(d).error().startsWith("untrusted:") && TrustedHosts.isTrusted(AudioUrls.host(state.trackId()))) {
         ch.requestedTrack[d] = "";
      }

      if (!s.equals(ch.requestedTrack[d])) {
         if (s.isEmpty()) {
            engine.unload(ch, d);
         } else if (state.source() == SourceType.YOUTUBE) {
            BlockPos blockpos = ch.pos();
            String s3 = state.trackId();
            if (YtDlpAudio.available()) {
               engine.load(ch, d, s, () -> {
                  return YtDlpAudio.open(s3);
               }, UrlAudio.executor());
            } else {
               engine.load(ch, d, s, () -> {
                  return WaterMediaStream.open(blockpos, d, s3);
               }, UrlAudio.executor());
            }
         } else if (state.source() == SourceType.URL) {
            String s2 = state.trackId();
            String s4 = AudioUrls.host(s2);
            if (!DJNightclubConfig.URL_AUDIO.get()) {
               engine.fail(ch, d, s, "disabled");
            } else if (!TrustedHosts.isTrusted(s4)) {
               engine.fail(ch, d, s, "untrusted:" + s4);
               TrustedHosts.notifyUntrusted(s4);
            } else {
               engine.load(ch, d, s, () -> {
                  return UrlAudio.open(s2);
               }, UrlAudio.executor());
            }
         } else {
            Optional<Path> optional = MusicLibrary.get().resolve(s);
            if (optional.isEmpty()) {
               optional = SharedTracks.find(state.hash());
            }

            if (optional.isPresent()) {
               engine.load(ch, d, s, optional.get());
            } else if (SharedTracks.isValidHash(state.hash())) {
               if (state.isShared()) {
                  ShareClient.request(state.hash());
                  engine.fail(ch, d, s, "share-downloading");
               } else {
                  engine.fail(ch, d, s, "share-waiting");
               }
            } else {
               engine.fail(ch, d, s, "missing");
            }
         }

         ch.appliedRevision[d] = Integer.MIN_VALUE;
      } else if (!s.isEmpty()) {
         TableChannel.DeckStatus tablechannel$deckstatus = ch.status(d);
         CueMonitor.Cue cuemonitor$cue = CueMonitor.get(ch.pos(), d);
         boolean flag = cuemonitor$cue.active && !state.isPlaying();
         ch.cueMode[d] = !cuemonitor$cue.active ? 0 : (flag ? 2 : 1);
         if (tablechannel$deckstatus.loaded() && s.equals(tablechannel$deckstatus.track())) {
            if (state.source() == SourceType.YOUTUBE && state.durationMs() <= 0L && tablechannel$deckstatus.lengthMs() > 0L) {
               ModNetwork.sendToServer(new DeckActionPacket(ch.pos(), d, DeckAction.SET_DURATION, state.trackId(), "", tablechannel$deckstatus.lengthMs()));
            }
            if (ch.scratching[d]) {
               if (System.currentTimeMillis() - ch.scratchUpdated[d] > 2000L) {
                  engine.scratchEnd(ch, d);
               }

            } else if (flag) {
               if (!s.equals(cuemonitor$cue.track)) {
                  cuemonitor$cue.track = s;
                  cuemonitor$cue.positionMs = state.positionMs(gameTime);
                  cuemonitor$cue.dirty = true;
               }

               if (cuemonitor$cue.dirty) {
                  cuemonitor$cue.dirty = false;
                  engine.apply(ch, d, cuemonitor$cue.playing, cuemonitor$cue.positionMs, true);
               } else if (cuemonitor$cue.playing) {
                  cuemonitor$cue.positionMs = tablechannel$deckstatus.positionMs();
                  boolean flag3 = tablechannel$deckstatus.lengthMs() > 0L && tablechannel$deckstatus.positionMs() >= tablechannel$deckstatus.lengthMs() - 50L;
                  if (flag3) {
                     cuemonitor$cue.playing = false;
                  }
               }

               ch.appliedRevision[d] = Integer.MIN_VALUE;
            } else {
               boolean flag1 = state.state() == PlayState.PLAYING;
               long i = state.positionMs(gameTime);
               if (ch.appliedRevision[d] != state.revision()) {
                  ch.appliedRevision[d] = state.revision();
                  engine.apply(ch, d, flag1, i, true);
               } else if (checkDrift && flag1 && !state.isLive()) {
                  boolean flag2 = tablechannel$deckstatus.lengthMs() > 0L && tablechannel$deckstatus.positionMs() >= tablechannel$deckstatus.lengthMs() - 50L;
                  if (!flag2 && (!tablechannel$deckstatus.playing() || Math.abs(tablechannel$deckstatus.positionMs() - i) > 1500L)) {
                     engine.apply(ch, d, true, i, true);
                  }
               }

            }
         }
      }
   }

   public static record Source(BlockPos pos, float gain, double dist, double max) {
   }
}
