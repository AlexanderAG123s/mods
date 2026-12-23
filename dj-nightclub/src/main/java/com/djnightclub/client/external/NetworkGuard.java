package com.djnightclub.client.external;

import com.djnightclub.util.ErrorText;
import java.io.IOException;
import java.net.Inet4Address;
import java.net.Inet6Address;
import java.net.InetAddress;
import java.net.UnknownHostException;

public final class NetworkGuard {
   private NetworkGuard() {
   }

   public static void checkHost(String host, boolean allowPrivate) throws IOException {
      InetAddress[] ainetaddress;
      try {
         ainetaddress = InetAddress.getAllByName(host);
      } catch (UnknownHostException unknownhostexception) {
         throw ErrorText.io("dj_nightclub.err.unknown_host", host);
      }

      if (!allowPrivate) {
         for(InetAddress inetaddress : ainetaddress) {
            if (!isPublic(inetaddress)) {
               throw ErrorText.io("dj_nightclub.err.local_address", host);
            }
         }

      }
   }

   public static boolean isPublic(InetAddress a) {
      if (!a.isAnyLocalAddress() && !a.isLoopbackAddress() && !a.isLinkLocalAddress() && !a.isSiteLocalAddress() && !a.isMulticastAddress()) {
         byte[] abyte = a.getAddress();
         if (a instanceof Inet4Address) {
            int i = abyte[0] & 255;
            int j = abyte[1] & 255;
            if (i == 0) {
               return false;
            }

            if (i == 100 && j >= 64 && j <= 127) {
               return false;
            }

            if (i == 192 && j == 0 && (abyte[2] & 255) == 0) {
               return false;
            }

            if (i == 198 && (j == 18 || j == 19)) {
               return false;
            }

            if (i >= 240) {
               return false;
            }
         } else if (a instanceof Inet6Address) {
            if ((abyte[0] & 254) == 252) {
               return false;
            }

            if ((abyte[0] & 255) == 254 && (abyte[1] & 192) == 192) {
               return false;
            }
         }

         return true;
      } else {
         return false;
      }
   }
}
