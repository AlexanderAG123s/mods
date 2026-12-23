package com.djnightclub.dj;

import java.util.BitSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

public final class VideoWave {
   public static final int BINS = 600;
   private final byte[] levels = new byte[600];
   private final BitSet heard = new BitSet(600);

   public float level(int bin) {
      return (float)(this.levels[bin] & 255) / 255.0F;
   }

   public boolean heard(int bin) {
      return this.heard.get(bin);
   }

   public int heardCount() {
      return this.heard.cardinality();
   }

   public boolean record(int bin, float level) {
      if (bin >= 0 && bin < 600) {
         int i = Math.max(0, Math.min(255, Math.round(level * 255.0F)));
         boolean flag = !this.heard.get(bin) || i > (this.levels[bin] & 255);
         if (flag) {
            this.levels[bin] = (byte)Math.max(i, this.levels[bin] & 255);
            this.heard.set(bin);
         }

         return flag;
      } else {
         return false;
      }
   }

   public boolean fillFrom(VideoWave o) {
      boolean flag = false;

      for(int i = o.heard.nextSetBit(0); i >= 0; i = o.heard.nextSetBit(i + 1)) {
         if (!this.heard.get(i)) {
            this.levels[i] = o.levels[i];
            this.heard.set(i);
            flag = true;
         }
      }

      return flag;
   }

   public CompoundTag save() {
      CompoundTag compoundtag = new CompoundTag();
      compoundtag.putByteArray("L", (byte[])this.levels.clone());
      compoundtag.putLongArray("H", this.heard.toLongArray());
      return compoundtag;
   }

   public static VideoWave load(CompoundTag t) {
      VideoWave videowave = new VideoWave();
      byte[] abyte = t.getByteArray("L");
      System.arraycopy(abyte, 0, videowave.levels, 0, Math.min(abyte.length, 600));
      BitSet bitset = BitSet.valueOf(t.getLongArray("H"));
      if (bitset.length() > 600) {
         bitset.clear(600, bitset.length());
      }

      videowave.heard.or(bitset);
      return videowave;
   }

   public void write(FriendlyByteBuf buf) {
      buf.writeByteArray(this.levels);
      long[] along = this.heard.toLongArray();
      buf.writeVarInt(along.length);

      for(long i : along) {
         buf.writeLong(i);
      }

   }

   public static VideoWave read(FriendlyByteBuf buf) {
      VideoWave videowave = new VideoWave();
      byte[] abyte = buf.readByteArray(600);
      System.arraycopy(abyte, 0, videowave.levels, 0, Math.min(abyte.length, 600));
      int i = buf.readVarInt();
      if (i >= 0 && i <= 10) {
         long[] along = new long[i];

         for(int j = 0; j < i; ++j) {
            along[j] = buf.readLong();
         }

         BitSet bitset = BitSet.valueOf(along);
         if (bitset.length() > 600) {
            bitset.clear(600, bitset.length());
         }

         videowave.heard.or(bitset);
         return videowave;
      } else {
         throw new IllegalArgumentException("Forma de onda no v\u00e1lida");
      }
   }
}
