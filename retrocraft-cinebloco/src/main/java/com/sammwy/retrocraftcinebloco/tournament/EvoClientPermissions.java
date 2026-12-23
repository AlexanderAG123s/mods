package com.sammwy.retrocraftcinebloco.tournament;

import com.sammwy.retrocraftcinebloco.client.hud.DynamicIslandHud;
import net.minecraft.client.Minecraft;

/**
 * Client-side cached EVO Admin application permission status.
 */
public final class EvoClientPermissions {

    private static boolean hasAdminApp = false;

    private EvoClientPermissions() {}

    public static boolean hasAdminApp() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) {
            if (mc.player.hasPermissions(2) || mc.player.isCreative() || mc.hasSingleplayerServer()) {
                return true;
            }
        }
        return hasAdminApp;
    }

    public static void setAdminApp(boolean granted) {
        hasAdminApp = granted;
    }
}

