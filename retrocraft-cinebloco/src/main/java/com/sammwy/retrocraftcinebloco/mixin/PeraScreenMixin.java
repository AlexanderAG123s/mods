package com.sammwy.retrocraftcinebloco.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.cinebloco.client.peraos.PeraScreen;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = PeraScreen.class, remap = false)
public abstract class PeraScreenMixin {

    @Inject(method = "m_88315_", at = @At("HEAD"))
    private void retrocraft$onRenderHead(GuiGraphics g, int mx, int my, float partialTick, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Inject(method = "imagemPlana", at = @At("HEAD"))
    private void retrocraft$onImagemPlana(GuiGraphics g, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}

