package com.sammwy.retrocraftcinebloco.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.cinebloco.client.mao.Celular3D;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Celular3D.class, remap = false)
public abstract class Celular3DMixin {

    @Inject(method = "desenharNaMao", at = @At("HEAD"))
    private static void retrocraft$onDesenharNaMao(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight, LocalPlayer player, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Inject(method = "tela", at = @At("HEAD"))
    private static void retrocraft$onTela(PoseStack poseStack, MultiBufferSource bufferSource, float alpha, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }
}

