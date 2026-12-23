package com.djnightclub.client.external;

import com.djnightclub.DJNightclub;
import com.djnightclub.config.DJNightclubConfig;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.ClickEvent.Action;

public final class TrustedHosts {
   public static final String COMMAND = "dj-nightclub-client";
   private static final Set<String> notified = new HashSet<>();

   private TrustedHosts() {
   }

   public static boolean isTrusted(String host) {
      if (host != null && !host.isEmpty()) {
         if (DJNightclubConfig.URL_TRUST_ALL.get()) {
            return true;
         } else {
            String s = host.toLowerCase(Locale.ROOT);
            return DJNightclubConfig.URL_TRUSTED_HOSTS.get().stream().anyMatch((t) -> {
               return t.equalsIgnoreCase(s);
            });
         }
      } else {
         return false;
      }
   }

   public static void trust(String host) {
      if (host != null && !host.isEmpty() && !isTrusted(host)) {
         List<String> list = new ArrayList<>(DJNightclubConfig.URL_TRUSTED_HOSTS.get());
         list.add(host.toLowerCase(Locale.ROOT));
         DJNightclubConfig.URL_TRUSTED_HOSTS.set(list);

         try {
            DJNightclubConfig.URL_TRUSTED_HOSTS.save();
         } catch (RuntimeException runtimeexception) {
            DJNightclub.LOGGER.warn("No se pudo guardar la lista de servidores permitidos: {}", runtimeexception.getMessage());
         }

         DJNightclub.LOGGER.info("Servidor de audio permitido: {}", host);
      }
   }

   public static void notifyUntrusted(String host) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.player != null && notified.add(host)) {
         String cmd = "/dj-nightclub-client allow " + host;
         Component component = Component.translatable("dj_nightclub.chat.url_allow_button").withStyle((s) -> {
            return s.withColor(ChatFormatting.GREEN).withUnderlined(true).withClickEvent(new ClickEvent(Action.SUGGEST_COMMAND, cmd)).withHoverEvent(new HoverEvent(net.minecraft.network.chat.HoverEvent.Action.SHOW_TEXT, Component.translatable("dj_nightclub.chat.url_allow_hover", new Object[]{cmd})));
         });
         minecraft.player.sendSystemMessage(Component.translatable("dj_nightclub.chat.url_untrusted", new Object[]{host}).withStyle(ChatFormatting.GOLD).append(" ").append(component));
      }
   }
}
