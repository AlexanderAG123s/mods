package com.djnightclub.dj;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.util.Mth;

public record ChannelSettings(float gain, float high, float mid, float low, float filter, DeckFx fx, float fxParam, float fxMix) {
   public static final ChannelSettings DEFAULT = new ChannelSettings(0.5F, 0.5F, 0.5F, 0.5F, 0.5F, DeckFx.NONE, 0.5F, 0.5F);

   public ChannelSettings {
      gain = knob(gain);
      high = knob(high);
      mid = knob(mid);
      low = knob(low);
      filter = knob(filter);
      fxParam = knob(fxParam);
      fxMix = knob(fxMix);
      if (fx == null) {
         fx = DeckFx.NONE;
      }

   }

   private static float knob(float v) {
      return Float.isFinite(v) ? Mth.clamp(v, 0.0F, 1.0F) : 0.5F;
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeFloat(this.gain);
      buf.writeFloat(this.high);
      buf.writeFloat(this.mid);
      buf.writeFloat(this.low);
      buf.writeFloat(this.filter);
      buf.writeVarInt(this.fx.ordinal());
      buf.writeFloat(this.fxParam);
      buf.writeFloat(this.fxMix);
   }

   public static ChannelSettings read(FriendlyByteBuf buf) {
      return new ChannelSettings(buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), DeckFx.byId(buf.readVarInt()), buf.readFloat(), buf.readFloat());
   }

   public CompoundTag save() {
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putFloat("Gain", this.gain);
      compoundtag.putFloat("High", this.high);
      compoundtag.putFloat("Mid", this.mid);
      compoundtag.putFloat("Low", this.low);
      compoundtag.putFloat("Filter", this.filter);
      compoundtag.putInt("Fx", this.fx.ordinal());
      compoundtag.putFloat("FxParam", this.fxParam);
      compoundtag.putFloat("FxMix", this.fxMix);
      return compoundtag;
   }

   public static ChannelSettings load(CompoundTag t) {
      return t != null && !t.isEmpty() ? new ChannelSettings(t.getFloat("Gain"), t.getFloat("High"), t.getFloat("Mid"), t.getFloat("Low"), t.getFloat("Filter"), DeckFx.byId(t.getInt("Fx")), t.getFloat("FxParam"), t.getFloat("FxMix")) : DEFAULT;
   }

   public ChannelSettings withGain(float v) {
      return new ChannelSettings(v, this.high, this.mid, this.low, this.filter, this.fx, this.fxParam, this.fxMix);
   }

   public ChannelSettings withHigh(float v) {
      return new ChannelSettings(this.gain, v, this.mid, this.low, this.filter, this.fx, this.fxParam, this.fxMix);
   }

   public ChannelSettings withMid(float v) {
      return new ChannelSettings(this.gain, this.high, v, this.low, this.filter, this.fx, this.fxParam, this.fxMix);
   }

   public ChannelSettings withLow(float v) {
      return new ChannelSettings(this.gain, this.high, this.mid, v, this.filter, this.fx, this.fxParam, this.fxMix);
   }

   public ChannelSettings withFilter(float v) {
      return new ChannelSettings(this.gain, this.high, this.mid, this.low, v, this.fx, this.fxParam, this.fxMix);
   }

   public ChannelSettings withFx(DeckFx v) {
      return new ChannelSettings(this.gain, this.high, this.mid, this.low, this.filter, v, this.fxParam, this.fxMix);
   }

   public ChannelSettings withFxParam(float v) {
      return new ChannelSettings(this.gain, this.high, this.mid, this.low, this.filter, this.fx, v, this.fxMix);
   }

   public ChannelSettings withFxMix(float v) {
      return new ChannelSettings(this.gain, this.high, this.mid, this.low, this.filter, this.fx, this.fxParam, v);
   }
}
