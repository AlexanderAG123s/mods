package com.djnightclub.network;

import com.djnightclub.DJNightclub;
import com.djnightclub.platform.Services;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class ModNetwork {
   public static final int PROTOCOL_VERSION = 17;
   private static final List<ModNetwork.PacketType<?>> TYPES = new ArrayList<>();
   private static final Map<Class<?>, ModNetwork.PacketType<?>> BY_CLASS = new HashMap<>();

   private ModNetwork() {
   }

   private static <T extends ModPacket> void add(String name, Class<T> clazz, ModNetwork.Direction dir, Function<FriendlyByteBuf, T> decoder) {
      ModNetwork.PacketType<T> packettype = new ModNetwork.PacketType<>(DJNightclub.id(name), clazz, dir, decoder);
      TYPES.add(packettype);
      BY_CLASS.put(clazz, packettype);
   }

   public static List<ModNetwork.PacketType<?>> types() {
      return Collections.unmodifiableList(TYPES);
   }

   @SuppressWarnings("unchecked")
   public static <T extends ModPacket> ModNetwork.PacketType<T> type(Class<T> clazz) {
      ModNetwork.PacketType<?> packettype = BY_CLASS.get(clazz);
      if (packettype == null) {
         throw new IllegalArgumentException("Paquete no registrado: " + clazz.getName());
      } else {
         return (ModNetwork.PacketType<T>)packettype;
      }
   }

   public static void sendToServer(ModPacket packet) {
      Services.platform().sendToServer(packet);
   }

   public static void sendToPlayer(ServerPlayer player, ModPacket packet) {
      Services.platform().sendToPlayer(player, packet);
   }

   static {
      add("deck_action", DeckActionPacket.class, ModNetwork.Direction.TO_SERVER, DeckActionPacket::decode);
      add("mixer", MixerPacket.class, ModNetwork.Direction.TO_SERVER, MixerPacket::decode);
      add("channel", ChannelPacket.class, ModNetwork.Direction.TO_SERVER, ChannelPacket::decode);
      add("light_config", LightConfigPacket.class, ModNetwork.Direction.TO_SERVER, LightConfigPacket::decode);
      add("controller_refresh", ControllerPackets.Refresh.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.Refresh::decode);
      add("controller_set_light", ControllerPackets.SetLight.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.SetLight::decode);
      add("controller_neon_text", ControllerPackets.SetNeonText.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.SetNeonText::decode);
      add("controller_apply_preset", ControllerPackets.ApplyPreset.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.ApplyPreset::decode);
      add("controller_set_type", ControllerPackets.SetType.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.SetType::decode);
      add("controller_renumber", ControllerPackets.Renumber.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.Renumber::decode);
      add("controller_pyro", ControllerPackets.Pyro.class, ModNetwork.Direction.TO_SERVER, ControllerPackets.Pyro::decode);
      add("scratch", ScratchPackets.Scratch.class, ModNetwork.Direction.TO_SERVER, ScratchPackets.Scratch::decode);
      add("scratch_relay", ScratchPackets.Relay.class, ModNetwork.Direction.TO_CLIENT, ScratchPackets.Relay::decode);
      add("share_request_upload", SharePackets.RequestUpload.class, ModNetwork.Direction.TO_CLIENT, SharePackets.RequestUpload::decode);
      add("share_upload_chunk", SharePackets.UploadChunk.class, ModNetwork.Direction.TO_SERVER, SharePackets.UploadChunk::decode);
      add("share_request_download", SharePackets.RequestDownload.class, ModNetwork.Direction.TO_SERVER, SharePackets.RequestDownload::decode);
      add("share_download_chunk", SharePackets.DownloadChunk.class, ModNetwork.Direction.TO_CLIENT, SharePackets.DownloadChunk::decode);
      add("light_group", LightGroupPacket.class, ModNetwork.Direction.TO_SERVER, LightGroupPacket::decode);
      add("desk_lock", DeskLockPacket.class, ModNetwork.Direction.TO_SERVER, DeskLockPacket::decode);
      add("sampler_press", SamplerPackets.Press.class, ModNetwork.Direction.TO_SERVER, SamplerPackets.Press::decode);
      add("sampler_play", SamplerPackets.Play.class, ModNetwork.Direction.TO_CLIENT, SamplerPackets.Play::decode);
      add("neon_text", NeonTextPacket.class, ModNetwork.Direction.TO_SERVER, NeonTextPacket::decode);
      add("video_screen", VideoScreenPacket.class, ModNetwork.Direction.TO_SERVER, VideoScreenPacket::decode);
      add("sampler_assign", SamplerPackets.Assign.class, ModNetwork.Direction.TO_SERVER, SamplerPackets.Assign::decode);
      add("sampler_options", SamplerPackets.Options.class, ModNetwork.Direction.TO_SERVER, SamplerPackets.Options::decode);
      add("sequencer", SequencerPackets.Configure.class, ModNetwork.Direction.TO_SERVER, SequencerPackets.Configure::decode);
      add("sequencer_drop", SequencerPackets.Drop.class, ModNetwork.Direction.TO_SERVER, SequencerPackets.Drop::decode);
      add("sequencer_preset", SequencerPackets.StepPreset.class, ModNetwork.Direction.TO_SERVER, SequencerPackets.StepPreset::decode);
      add("deform", DeformPacket.class, ModNetwork.Direction.TO_CLIENT, DeformPacket::decode);
      add("audio_range", AudioRangePacket.class, ModNetwork.Direction.TO_CLIENT, AudioRangePacket::decode);
      add("queue", QueuePacket.class, ModNetwork.Direction.TO_SERVER, QueuePacket::decode);
      add("led_sync_group", LedSyncGroupPacket.class, ModNetwork.Direction.TO_SERVER, LedSyncGroupPacket::decode);
      add("light_show", ShowPacket.class, ModNetwork.Direction.TO_SERVER, ShowPacket::decode);
      add("glow_stick", GlowStickPacket.class, ModNetwork.Direction.TO_SERVER, GlowStickPacket::decode);
      add("video_wave_upload", VideoWavePackets.Upload.class, ModNetwork.Direction.TO_SERVER, VideoWavePackets.Upload::decode);
      add("video_wave_request", VideoWavePackets.Request.class, ModNetwork.Direction.TO_SERVER, VideoWavePackets.Request::decode);
      add("video_wave_data", VideoWavePackets.Data.class, ModNetwork.Direction.TO_CLIENT, VideoWavePackets.Data::decode);
   }

   public static enum Direction {
      TO_SERVER,
      TO_CLIENT;
   }

   public static record PacketType<T extends ModPacket>(ResourceLocation id, Class<T> clazz, ModNetwork.Direction direction, Function<FriendlyByteBuf, T> decoder) {
   }
}
