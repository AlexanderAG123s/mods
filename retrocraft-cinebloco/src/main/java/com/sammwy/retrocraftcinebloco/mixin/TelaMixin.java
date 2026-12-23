package com.sammwy.retrocraftcinebloco.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.cinebloco.client.peraos.Tela;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Tela.class, remap = false)
public abstract class TelaMixin {

    @Inject(method = "comecar(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"))
    private void retrocraft$onComecarHead(GuiGraphics g, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Inject(method = "comecar(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("RETURN"))
    private void retrocraft$onComecarReturn(GuiGraphics g, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Inject(method = "terminar()V", at = @At("RETURN"))
    private void retrocraft$onTerminar(CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}

