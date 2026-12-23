package com.djnightclub.client.audio;

import com.djnightclub.util.ErrorText;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

public final class DecoderFactory {
   private DecoderFactory() {
   }

   public static AudioDecoder open(Path path) throws IOException {
      byte[] abyte = new byte[12];

      int i;
      try (InputStream inputstream = Files.newInputStream(path)) {
         i = inputstream.readNBytes(abyte, 0, abyte.length);
      }

      if (i < 4) {
         throw ErrorText.io("dj_nightclub.err.empty_file");
      } else if (OggDecoder.looksLikeOgg(abyte)) {
         return new OggDecoder(path);
      } else if (WavDecoder.looksLikeWav(abyte)) {
         return new WavDecoder(path);
      } else if (Mp3Decoder.looksLikeMp3(abyte)) {
         return new Mp3Decoder(path);
      } else if (!Mp3Decoder.looksLikeAdts(abyte) && (i < 8 || abyte[4] != 102 || abyte[5] != 116 || abyte[6] != 121 || abyte[7] != 112)) {
         if (i < 5 || abyte[0] != 60 && (abyte[0] != -17 || abyte[3] != 60)) {
            throw ErrorText.io("dj_nightclub.err.unknown_format");
         } else {
            throw ErrorText.io("dj_nightclub.err.web_page");
         }
      } else {
         throw ErrorText.io("dj_nightclub.err.aac");
      }
   }
}
