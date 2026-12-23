package com.djnightclub.client.library;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class CoverExtractor {
   static final int MAX_BYTES = 16777216;

   private CoverExtractor() {
   }

   public static Optional<byte[]> read(Path file) {
      try {
         try (InputStream inputstream = Files.newInputStream(file)) {
            byte[] abyte = inputstream.readNBytes(12);
            if (abyte.length >= 10 && abyte[0] == 73 && abyte[1] == 68 && abyte[2] == 51) {
               int i = synchsafe(abyte, 6);
               if (i > 0 && i <= 16777216) {
                  byte[] abyte3 = inputstream.readNBytes(i - 2);
                  byte[] abyte4 = new byte[i + 10];
                  System.arraycopy(abyte, 0, abyte4, 0, 12);
                  System.arraycopy(abyte3, 0, abyte4, 12, abyte3.length);
                  return id3(abyte4);
               } else {
                  return Optional.empty();
               }
            } else if (abyte.length >= 12 && abyte[0] == 79 && abyte[1] == 103 && abyte[2] == 103 && abyte[3] == 83) {
               byte[] abyte2 = inputstream.readNBytes(16777204);
               byte[] abyte1 = new byte[12 + abyte2.length];
               System.arraycopy(abyte, 0, abyte1, 0, 12);
               System.arraycopy(abyte2, 0, abyte1, 12, abyte2.length);
               return ogg(abyte1);
            } else {
               return abyte.length < 12 || abyte[0] != 82 || abyte[1] != 73 || abyte[2] != 70 || abyte[3] != 70 || abyte[8] != 87 || abyte[9] != 65 || abyte[10] != 86 || abyte[11] != 69 ? Optional.empty() : wav(inputstream);
            }
         }
      } catch (RuntimeException | IOException ioexception) {
         return Optional.empty();
      }
   }

   static Optional<byte[]> id3(byte[] tag) {
      if (tag.length >= 10 && tag[0] == 73 && tag[1] == 68 && tag[2] == 51) {
         int i = tag[3] & 255;
         int j = tag[5] & 255;
         int k = Math.min(synchsafe(tag, 6), tag.length - 10);
         byte[] abyte = new byte[Math.max(0, k)];
         System.arraycopy(tag, 10, abyte, 0, abyte.length);
         if ((j & 128) != 0 && i < 4) {
            abyte = unsync(abyte);
         }

         int l = 0;
         if ((j & 64) != 0 && i >= 3 && abyte.length >= 4) {
            l = i == 3 ? 4 + readInt(abyte, 0) : synchsafe(abyte, 0);
         }

         byte[] abyte1 = null;
         int i1 = -1;
         boolean flag = i == 2;
         int j1 = flag ? 6 : 10;

         while(l + j1 <= abyte.length && abyte[l] != 0) {
            String s = new String(abyte, l, flag ? 3 : 4, StandardCharsets.ISO_8859_1);
            int k1 = flag ? (abyte[l + 3] & 255) << 16 | (abyte[l + 4] & 255) << 8 | abyte[l + 5] & 255 : (i == 4 ? synchsafe(abyte, l + 4) : readInt(abyte, l + 4));
            int l1 = flag ? 0 : (abyte[l + 8] & 255) << 8 | abyte[l + 9] & 255;
            int i2 = l + j1;
            if (k1 <= 0 || i2 + k1 > abyte.length) {
               break;
            }

            l = i2 + k1;
            boolean flag1 = flag ? s.equals("PIC") : s.equals("APIC");
            if (flag1) {
               byte[] abyte2 = new byte[k1];
               System.arraycopy(abyte, i2, abyte2, 0, k1);
               if (i == 4) {
                  if ((l1 & 12) != 0) {
                     continue;
                  }

                  if ((l1 & 1) != 0) {
                     if (abyte2.length < 4) {
                        continue;
                     }

                     byte[] abyte3 = new byte[abyte2.length - 4];
                     System.arraycopy(abyte2, 4, abyte3, 0, abyte3.length);
                     abyte2 = abyte3;
                  }

                  if ((l1 & 2) != 0) {
                     abyte2 = unsync(abyte2);
                  }
               }

               int[] aint = new int[1];
               byte[] abyte4 = flag ? picFrame(abyte2, aint) : apicFrame(abyte2, aint);
               if (abyte4 != null && abyte4.length != 0 && (abyte1 == null || aint[0] == 3 && i1 != 3)) {
                  abyte1 = abyte4;
                  i1 = aint[0];
               }
            }
         }

         return Optional.ofNullable(abyte1);
      } else {
         return Optional.empty();
      }
   }

   private static byte[] apicFrame(byte[] f, int[] type) {
      if (f.length < 4) {
         return null;
      } else {
         int i = f[0] & 255;

         int j;
         for(j = 1; j < f.length && f[j] != 0; ++j) {
         }

         ++j;
         if (j >= f.length) {
            return null;
         } else {
            type[0] = f[j++] & 255;
            j = skipText(f, j, i);
            if (j >= 0 && j < f.length) {
               byte[] abyte = new byte[f.length - j];
               System.arraycopy(f, j, abyte, 0, abyte.length);
               return abyte;
            } else {
               return null;
            }
         }
      }
   }

   private static byte[] picFrame(byte[] f, int[] type) {
      if (f.length < 6) {
         return null;
      } else {
         int i = f[0] & 255;
         type[0] = f[4] & 255;
         int j = skipText(f, 5, i);
         if (j >= 0 && j < f.length) {
            byte[] abyte = new byte[f.length - j];
            System.arraycopy(f, j, abyte, 0, abyte.length);
            return abyte;
         } else {
            return null;
         }
      }
   }

   private static int skipText(byte[] f, int p, int enc) {
      if (enc != 1 && enc != 2) {
         while(p < f.length && f[p] != 0) {
            ++p;
         }

         return p + 1;
      } else {
         while(p + 1 < f.length && (f[p] != 0 || f[p + 1] != 0)) {
            p += 2;
         }

         return p + 2;
      }
   }

   private static byte[] unsync(byte[] in) {
      byte[] abyte = new byte[in.length];
      int i = 0;

      for(int j = 0; j < in.length; ++j) {
         abyte[i++] = in[j];
         if ((in[j] & 255) == 255 && j + 1 < in.length && in[j + 1] == 0) {
            ++j;
         }
      }

      byte[] abyte1 = new byte[i];
      System.arraycopy(abyte, 0, abyte1, 0, i);
      return abyte1;
   }

   private static int synchsafe(byte[] b, int off) {
      return off + 4 > b.length ? 0 : (b[off] & 127) << 21 | (b[off + 1] & 127) << 14 | (b[off + 2] & 127) << 7 | b[off + 3] & 127;
   }

   private static int readInt(byte[] b, int off) {
      return off + 4 > b.length ? 0 : (b[off] & 255) << 24 | (b[off + 1] & 255) << 16 | (b[off + 2] & 255) << 8 | b[off + 3] & 255;
   }

   private static Optional<byte[]> wav(InputStream in) throws IOException {
      long j;
      long l;
      for(l = 12L; l < 2147483648L; l += j) {
         byte[] abyte = in.readNBytes(8);
         if (abyte.length < 8) {
            return Optional.empty();
         }

         String s = new String(abyte, 0, 4, StandardCharsets.ISO_8859_1);
         long i = (long)abyte[4] & 255L | ((long)abyte[5] & 255L) << 8 | ((long)abyte[6] & 255L) << 16 | ((long)abyte[7] & 255L) << 24;
         l += 8L;
         if (s.equalsIgnoreCase("id3 ")) {
            if (i > 16777216L) {
               return Optional.empty();
            }

            return id3(in.readNBytes((int)i));
         }

         j = i + (i & 1L);
         long k = in.skip(j);
         if (k < j) {
            return Optional.empty();
         }
      }

      return Optional.empty();
   }

   static Optional<byte[]> ogg(byte[] data) {
      List<byte[]> list = new ArrayList<>();
      ByteArrayOutputStream bytearrayoutputstream = new ByteArrayOutputStream();
      int i = 0;
      int j = 0;
      boolean flag = true;

      while(true) {
         if (i + 27 <= data.length && list.size() < 2) {
            if (data[i] == 79 && data[i + 1] == 103 && data[i + 2] == 103 && data[i + 3] == 83) {
               int k = data[i + 14] & 255 | (data[i + 15] & 255) << 8 | (data[i + 16] & 255) << 16 | (data[i + 17] & 255) << 24;
               int l = data[i + 26] & 255;
               int i1 = i + 27;
               if (i1 + l > data.length) {
                  return Optional.empty();
               }

               int j1 = 0;

               for(int k1 = 0; k1 < l; ++k1) {
                  j1 += data[i1 + k1] & 255;
               }

               int k2 = i1 + l;
               if (k2 + j1 > data.length) {
                  return Optional.empty();
               }

               if (flag) {
                  j = k;
                  flag = false;
               }

               if (k == j) {
                  int l1 = k2;

                  for(int i2 = 0; i2 < l && list.size() < 2; ++i2) {
                     int j2 = data[i1 + i2] & 255;
                     bytearrayoutputstream.write(data, l1, j2);
                     l1 += j2;
                     if (j2 < 255) {
                        list.add(bytearrayoutputstream.toByteArray());
                        bytearrayoutputstream.reset();
                     }
                  }
               }

               i = k2 + j1;
               continue;
            }

            return Optional.empty();
         }

         if (list.size() < 2) {
            return Optional.empty();
         }

         return vorbisComments(list.get(1));
      }
   }

   private static Optional<byte[]> vorbisComments(byte[] p) {
      if (p.length >= 7 && p[0] == 3 && (new String(p, 1, 6, StandardCharsets.ISO_8859_1)).equals("vorbis")) {
         int i = 7;
         int j = readIntLE(p, i);
         i += 4 + j;
         int k = readIntLE(p, i);
         i += 4;
         byte[] abyte = null;

         for(int l = 0; l < k && i + 4 <= p.length; ++l) {
            int i1 = readIntLE(p, i);
            i += 4;
            if (i1 < 0 || i + i1 > p.length) {
               break;
            }

            int j1 = -1;

            for(int k1 = i; k1 < i + i1; ++k1) {
               if (p[k1] == 61) {
                  j1 = k1;
                  break;
               }
            }

            if (j1 > 0) {
               String s1 = (new String(p, i, j1 - i, StandardCharsets.US_ASCII)).toUpperCase(Locale.ROOT);
               if (s1.equals("METADATA_BLOCK_PICTURE") || s1.equals("COVERART")) {
                  String s = new String(p, j1 + 1, i + i1 - j1 - 1, StandardCharsets.US_ASCII);

                  try {
                     byte[] abyte1 = Base64.getMimeDecoder().decode(s);
                     if (s1.equals("COVERART")) {
                        abyte = abyte1;
                     } else {
                        byte[] abyte2 = flacPicture(abyte1);
                        if (abyte2 != null) {
                           return Optional.of(abyte2);
                        }
                     }
                  } catch (IllegalArgumentException illegalargumentexception) {
                  }
               }
            }

            i += i1;
         }

         return Optional.ofNullable(abyte);
      } else {
         return Optional.empty();
      }
   }

   private static byte[] flacPicture(byte[] b) {
      int i = 4;
      int j = readInt(b, i);
      i += 4 + j;
      int k = readInt(b, i);
      i += 4 + k + 16;
      int l = readInt(b, i);
      i += 4;
      if (j >= 0 && k >= 0 && l > 0 && i + l <= b.length) {
         byte[] abyte = new byte[l];
         System.arraycopy(b, i, abyte, 0, l);
         return abyte;
      } else {
         return null;
      }
   }

   private static int readIntLE(byte[] b, int off) {
      return off + 4 > b.length ? 0 : b[off] & 255 | (b[off + 1] & 255) << 8 | (b[off + 2] & 255) << 16 | (b[off + 3] & 255) << 24;
   }
}
