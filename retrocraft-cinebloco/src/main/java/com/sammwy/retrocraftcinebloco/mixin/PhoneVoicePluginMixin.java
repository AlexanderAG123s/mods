package com.sammwy.retrocraftcinebloco.mixin;

import com.nathan.mobilenetworks.calls.PhoneVoicePlugin;
import com.sammwy.retrocraftcinebloco.call.CallManager;
import com.sammwy.retrocraftcinebloco.call.PeraCallVoicePlugin;
import de.maxhenkel.voicechat.api.events.LocationalSoundPacketEvent;
import de.maxhenkel.voicechat.api.events.MicrophonePacketEvent;
import de.maxhenkel.voicechat.api.events.StaticSoundPacketEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Ensures MobileNetworks' strict Simple Voice Chat packet firewall does not drop
 * PeraPhone Simple-VC call audio packets (StaticSoundPacket & Speakerphone LocationalSoundPacket).
 */
@Mixin(value = PhoneVoicePlugin.class, remap = false)
public abstract class PhoneVoicePluginMixin {

    @Inject(method = "lambda$registerEvents$1", at = @At("HEAD"), cancellable = true, require = 0)
    private static void retrocraft$allowPeraCallStatic(StaticSoundPacketEvent event, CallbackInfo ci) {
        if (PeraCallVoicePlugin.isForwarding()) {
            ci.cancel();
        }
    }

    @Inject(method = "lambda$registerEvents$0", at = @At("HEAD"), cancellable = true, require = 0)
    private void retrocraft$allowPeraCallLocational(LocationalSoundPacketEvent event, CallbackInfo ci) {
        if (PeraCallVoicePlugin.isForwarding()) {
            ci.cancel();
        }
    }

    @Inject(method = "microphone", at = @At("HEAD"), cancellable = true, require = 0)
    private void retrocraft$allowPeraCallMicrophone(MicrophonePacketEvent event, CallbackInfo ci) {
        if (event != null && event.getSenderConnection() != null && event.getSenderConnection().getPlayer() != null) {
            if (CallManager.get().isInActiveCall(event.getSenderConnection().getPlayer().getUuid())) {
                // Handled by PeraCallVoicePlugin at higher priority; avoid MobileNetworks cancelling or double-routing
                ci.cancel();
            }
        }
    }
}
