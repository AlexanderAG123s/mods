package com.sammwy.retrocraftcinebloco.mixin;

import com.nathan.mobilenetworks.client.CallClient;
import com.sammwy.retrocraftcinebloco.client.call.CallClientManager;
import de.maxhenkel.voicechat.api.events.ClientReceiveSoundEvent;
import de.maxhenkel.voicechat.api.events.ClientSoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Allows PeraPhone Simple-VC call audio to play and transmit cleanly on the client
 * even when MobileNetworks' proximity/static audio restriction policy is active.
 */
@Mixin(value = CallClient.class, remap = false)
public abstract class CallClientVoiceMixin {

    @Inject(method = "lambda$registerVoiceEvents$3", at = @At("HEAD"), cancellable = true, require = 0)
    private static void retrocraft$allowReceivePeraCallStatic(ClientReceiveSoundEvent.StaticSound event, CallbackInfo ci) {
        if (CallClientManager.get().isInActiveCall()) {
            ci.cancel();
        }
    }

    @Inject(method = "lambda$registerVoiceEvents$0", at = @At("HEAD"), cancellable = true, require = 0)
    private static void retrocraft$allowSendPeraCallMic(ClientSoundEvent event, CallbackInfo ci) {
        if (CallClientManager.get().isInActiveCall() && !CallClientManager.get().isLocalMuted()) {
            ci.cancel();
        }
    }
}
