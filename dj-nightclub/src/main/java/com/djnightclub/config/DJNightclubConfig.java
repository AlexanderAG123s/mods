package com.djnightclub.config;

import com.djnightclub.platform.ConfigBuilder;
import com.djnightclub.platform.ConfigValue;
import com.djnightclub.platform.Services;
import java.util.List;

public final class DJNightclubConfig {
   public static final Object COMMON_SPEC;
   public static final Object CLIENT_SPEC;
   public static final ConfigValue<Integer> CONTROL_RADIUS;
   public static final ConfigValue<Integer> VANILLA_LIGHT_MAX;
   public static final ConfigValue<Boolean> FLAME_DAMAGE;
   public static final ConfigValue<Double> INTERACT_DISTANCE;
   public static final ConfigValue<Integer> MAX_BEAM_LENGTH;
   public static final ConfigValue<Boolean> ALLOW_URL_AUDIO;
   public static final ConfigValue<Boolean> SHARE_TRACKS;
   public static final ConfigValue<Integer> SHARE_MAX_MB;
   public static final ConfigValue<Integer> SHARE_STORE_MB;
   public static final ConfigValue<Double> AUDIO_FULL_VOLUME_RADIUS;
   public static final ConfigValue<Integer> TABLE_AUDIO_DISTANCE;
   public static final ConfigValue<Integer> SPEAKER_AUDIO_DISTANCE;
   public static final ConfigValue<Integer> AUDIO_BUFFER_MS;
   public static final ConfigValue<Boolean> ROOM_ACOUSTICS;
   public static final ConfigValue<Boolean> RGB_LIGHTING;
   public static final ConfigValue<Integer> RGB_MAX_LIGHTS;
   public static final ConfigValue<Double> RGB_STRENGTH;
   public static final ConfigValue<Boolean> RGB_SHADOWS;
   public static final ConfigValue<Boolean> HANDHELD_LIGHTS;
   public static final ConfigValue<Boolean> BEAMS;
   public static final ConfigValue<Integer> BEAM_SEGMENTS;
   public static final ConfigValue<Integer> BEAM_QUALITY;
   public static final ConfigValue<Integer> BEAM_DISTANCE;
   public static final ConfigValue<Integer> LIGHT_DISTANCE;
   public static final ConfigValue<Double> PYRO_PARTICLES;
   public static final ConfigValue<Integer> MAX_AUDIBLE_TABLES;
   public static final ConfigValue<Boolean> SCREEN_ALLOW_IMAGES;
   public static final ConfigValue<Integer> SCREEN_MAX_SIZE;
   public static final ConfigValue<Boolean> SCREEN_SHOW_IMAGES;
   public static final ConfigValue<Boolean> DANCING_VILLAGERS;
   public static final ConfigValue<Boolean> COCKTAIL_VISUALS;
   public static final ConfigValue<Integer> SCREEN_SHAKE_DB;
   public static final ConfigValue<Integer> SCREEN_SHAKE_STRENGTH;
   public static final ConfigValue<Boolean> REDUCE_FLASHING;
   public static final ConfigValue<Double> DJ_TABLE_UI_SCALE;
   public static final ConfigValue<Double> LIGHT_DESK_UI_SCALE;
   public static final ConfigValue<Double> PYRO_DESK_UI_SCALE;
   public static final ConfigValue<Boolean> COVER_ART;
   public static final ConfigValue<Boolean> URL_AUDIO;
   public static final ConfigValue<Boolean> URL_TRUST_ALL;
   public static final ConfigValue<List<? extends String>> URL_TRUSTED_HOSTS;
   public static final ConfigValue<Boolean> URL_ALLOW_PRIVATE;
   public static final ConfigValue<Integer> URL_MAX_DOWNLOAD_MB;
   public static final ConfigValue<Integer> URL_CACHE_MB;

   private DJNightclubConfig() {
   }

   public static double interactDistanceSq() {
      double d0 = INTERACT_DISTANCE.get();
      return d0 * d0;
   }

   static {
      ConfigBuilder configbuilder = ConfigEntries.recording(Services.platform().configBuilder(), false);
      configbuilder.push("gameplay");
      CONTROL_RADIUS = configbuilder.comment("Half-size of the cubic area controlled by the Lighting Desk and the Pyro Desk", "(25 = 51x51x51 cube centred on the desk).").defineInRange("controllerRange", 25, 4, 48);
      VANILLA_LIGHT_MAX = configbuilder.comment("Maximum normal (vanilla, 0-15) white light emitted by DJ Nightclub lights on top of their color.", "0 = color light only (default). Note: with 0, DJ Nightclub lights do not stop mobs from spawning.").defineInRange("whiteLight", 0, 0, 15);
      FLAME_DAMAGE = configbuilder.comment("Flame machines set entities inside the flame jet on fire.").define("flameDamage", true);
      INTERACT_DISTANCE = configbuilder.comment("Maximum distance from which a player can control a DJ Nightclub block.").defineInRange("interactDistance", 12.0D, 4.0D, 32.0D);
      MAX_BEAM_LENGTH = configbuilder.comment("Maximum beam length of disco spotlights.").defineInRange("maxBeamLength", 32, 4, 64);
      ALLOW_URL_AUDIO = configbuilder.comment("Allows loading direct audio links (MP3/OGG/WAV files and MP3 radio streams) into DJ tables.", "Each player also chooses in their client config which servers they accept downloads from.").define("allowUrlAudio", true);
      TABLE_AUDIO_DISTANCE = configbuilder.comment("How far (blocks) the music of a DJ Table is heard. Sent to every player when they join.").defineInRange("tableAudioDistance", 48, 8, 160);
      SPEAKER_AUDIO_DISTANCE = configbuilder.comment("How far (blocks) the music of a connected Speaker is heard (a Subwoofer reaches 40% more).", "Sent to every player when they join.").defineInRange("speakerAudioDistance", 48, 8, 200);
      MAX_AUDIBLE_TABLES = configbuilder.comment("How many DJ Tables each player hears at once (the closest ones). Each one decodes its music.", "Sent to every player when they join.").defineInRange("maxAudibleTables", 4, 1, 8);
      SCREEN_ALLOW_IMAGES = configbuilder.comment("Players can put their own images, GIFs and videos on Video Screens (images from their folder are", "shared through the server like songs). Off = only text, now playing and countdown.").define("screenAllowImages", true);
      SCREEN_MAX_SIZE = configbuilder.comment("Biggest Video Screen made of joined panels (blocks per side).").defineInRange("screenMaxSize", 16, 1, 32);
      SHARE_TRACKS = configbuilder.comment("Shares the songs from each DJ's folder: the server keeps a copy (config/dj_nightclub/shared) and sends it", "to players who do not have it. Only use music you have the right to share.").define("shareTracks", true);
      SHARE_MAX_MB = configbuilder.comment("Maximum size of a shared song (MB).").defineInRange("shareMaxMb", 60, 1, 1024);
      SHARE_STORE_MB = configbuilder.comment("Maximum size of config/dj_nightclub/shared on the server (MB). Least recently used songs are deleted first.").defineInRange("shareStoreMb", 2048, 50, 65536);
      configbuilder.pop();
      COMMON_SPEC = configbuilder.build();
      ConfigBuilder configbuilder1 = ConfigEntries.recording(Services.platform().configBuilder(), true);
      configbuilder1.push("audio");
      AUDIO_FULL_VOLUME_RADIUS = configbuilder1.comment("Distance to the table within which music plays at full volume.").defineInRange("fullVolumeRadius", 10.0D, 1.0D, 64.0D);
      AUDIO_BUFFER_MS = configbuilder1.comment("Audio output buffer in milliseconds (higher = more stable, more latency).").defineInRange("bufferMs", 120, 40, 500);
      ROOM_ACOUSTICS = configbuilder1.comment("Outside a room built with Acoustic Panels, its DJ Table sounds muffled (only the bass gets through) and quieter.", "Only affects DJ Nightclub music, on this client.").define("roomAcoustics", true);
      configbuilder1.pop();
      configbuilder1.push("interface");
      DJ_TABLE_UI_SCALE = configbuilder1.comment("DJ Table interface size: screen pixels per GUI unit (1, 1.5, 2...).", "0 = automatic. Can also be changed with the \"Size\" button on the table itself.").defineInRange("djTableUiScale", 0.0D, 0.0D, 8.0D);
      LIGHT_DESK_UI_SCALE = configbuilder1.comment("Lighting Desk interface size: screen pixels per GUI unit (1, 1.5, 2...). 0 = automatic.").defineInRange("lightDeskUiScale", 0.0D, 0.0D, 8.0D);
      PYRO_DESK_UI_SCALE = configbuilder1.comment("Pyro Desk interface size: screen pixels per GUI unit (1, 1.5, 2...). 0 = automatic.").defineInRange("pyroDeskUiScale", 0.0D, 0.0D, 8.0D);
      COVER_ART = configbuilder1.comment("Shows song covers (the picture inside MP3/OGG/WAV files, and YouTube thumbnails) in the lists and in the", "middle of the deck records. They load after the music, in the background.").define("coverArt", true);
      SCREEN_SHOW_IMAGES = configbuilder1.comment("Shows the images, GIFs and videos other players put on Video Screens. Off = they show a blank screen.").define("screenImages", true);
      configbuilder1.pop();
      configbuilder1.push("links");
      URL_AUDIO = configbuilder1.comment("Play direct audio links loaded into DJ tables.").define("enabled", true);
      URL_TRUST_ALL = configbuilder1.comment("Download from any server without asking. If false, only from servers in 'trustedHosts'", "(links you paste yourself are added automatically). Note: that server sees your IP address.").define("trustAllHosts", false);
      URL_TRUSTED_HOSTS = configbuilder1.comment("Servers you accept audio downloads from (for example \"archive.org\").").defineStringList("trustedHosts", List.of(), (o) -> {
         if (o instanceof String s) {
            if (!s.isBlank() && s.length() < 256) {
               return true;
            }
         }

         return false;
      });
      URL_ALLOW_PRIVATE = configbuilder1.comment("Allow links to local network addresses (192.168.x.x, localhost...). Disabled so that nobody", "can make your game connect to devices on your network.").define("allowPrivateAddresses", false);
      URL_MAX_DOWNLOAD_MB = configbuilder1.comment("Maximum size of a downloaded audio file (MB).").defineInRange("maxDownloadMb", 100, 1, 1024);
      URL_CACHE_MB = configbuilder1.comment("Maximum size of the download cache in config/dj_nightclub/cache (MB). Oldest files are deleted first.").defineInRange("cacheMb", 512, 16, 8192);
      configbuilder1.pop();
      configbuilder1.push("lighting");
      RGB_LIGHTING = configbuilder1.comment("Enables screen-space RGB lighting (colored light on surfaces).").define("rgbLighting", true);
      RGB_MAX_LIGHTS = configbuilder1.comment("Maximum number of colored lights processed per frame (the closest ones).").defineInRange("maxLights", 32, 1, 64);
      RGB_STRENGTH = configbuilder1.comment("Global strength of the colored light.").defineInRange("strength", 1.0D, 0.0D, 3.0D);
      RGB_SHADOWS = configbuilder1.comment("EXPERIMENTAL. Approximate screen-space shadows: reduce light passing through walls, but only know", "the visible geometry and can leave dark silhouettes behind objects. Moderate GPU cost.").define("screenSpaceShadows", false);
      HANDHELD_LIGHTS = configbuilder1.comment("RGB lights held in hand emit dynamic colored light.").define("handheldLights", true);
      REDUCE_FLASHING = configbuilder1.comment("Reduce flashing: strobes become soft pulses and no light changes abruptly more than 1.5 times per second", "(for people sensitive to flashing lights).").define("reduceFlashing", false);
      BEAMS = configbuilder1.comment("Draw the volumetric beams of disco spotlights.").define("beams", true);
      BEAM_SEGMENTS = configbuilder1.comment("Cone segments of each beam (quality).").defineInRange("beamSegments", 12, 6, 32);
      BEAM_QUALITY = configbuilder1.comment("Beam quality for big shows: 1 = low (fewer and shorter beams far away, best for servers with hundreds of lights),", "2 = medium (default), 3 = high (every detail at any distance, uses more FPS).").defineInRange("beamQuality", 2, 1, 3);
      configbuilder1.pop();
      configbuilder1.push("performance");
      BEAM_DISTANCE = configbuilder1.comment("Distance (blocks) up to which spotlight and laser beams are drawn.").defineInRange("beamDistance", 96, 16, 128);
      LIGHT_DISTANCE = configbuilder1.comment("Lights farther than this (blocks) stop animating and casting coloured light until you get closer.").defineInRange("lightDistance", 80, 16, 128);
      PYRO_PARTICLES = configbuilder1.comment("Amount of pyrotechnics particles (smoke, confetti, sparks, bubbles, foam...): 1 = all, 0.1 = a tenth.").defineInRange("pyroParticles", 1.0D, 0.1D, 1.0D);
      configbuilder1.pop();
      configbuilder1.push("party");
      DANCING_VILLAGERS = configbuilder1.comment("Villagers near a DJ table that is playing dance to the beat (only how they are drawn on your screen).").define("dancingVillagers", true);
      COCKTAIL_VISUALS = configbuilder1.comment("Players who drink cocktails sway, stretch or bounce (only how they are drawn on your screen).").define("cocktailVisuals", true);
      SCREEN_SHAKE_DB = configbuilder1.comment("On every beat, the screen gives a little thump if the music you hear is louder than this (dB of the final mix, 0 = the maximum).").defineInRange("screenShakeDb", -14, -40, 0);
      SCREEN_SHAKE_STRENGTH = configbuilder1.comment("How strong the thump is, in % (100 = about two pixels). 0 = no shaking.").defineInRange("screenShakeStrength", 100, 0, 400);
      configbuilder1.pop();
      CLIENT_SPEC = configbuilder1.build();
   }
}
