package com.sammwy.perapay.mixin;

import com.sammwy.perapay.client.peraos.PeraWalletApp;
import dev.cinebloco.client.peraos.App;
import dev.cinebloco.client.peraos.PeraOS;
import dev.cinebloco.client.peraos.Tela;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;

@Mixin(value = PeraOS.class, priority = 1200, remap = false)
public abstract class PeraPayOSMixin {

    @Mutable
    @Shadow
    private List<String> grade;

    @Shadow
    public boolean tablet;

    @Shadow
    public int w;

    @Shadow
    public abstract void registrar(App app);

    @Inject(method = "<init>", at = @At("RETURN"))
    private void perapay$onInit(Tela.Modelo modelo, CallbackInfo ci) {
        try {
            this.registrar(new PeraWalletApp());
            if (this.grade != null) {
                List<String> updated = new ArrayList<>(this.grade);
                if (!updated.contains("perawallet")) {
                    updated.add("perawallet");
                }
                this.grade = updated;
            }
        } catch (Throwable ignored) {}
    }

    @Inject(method = "icone(Ljava/lang/String;)[I", at = @At("HEAD"), cancellable = true)
    private void perapay$onIcone(String id, CallbackInfoReturnable<int[]> cir) {
        if (cir.isCancelled()) return;
        if (net.minecraftforge.fml.ModList.get().isLoaded("retrocraft_cinebloco")) return;
        if ("perawallet".equals(id) && this.grade != null) {
            int idx = this.grade.indexOf(id);
            if (idx >= 0) {
                int col = idx % 4;
                int row = idx / 4;
                if (this.tablet) {
                    float f = (this.w - 166 - 8) / 4.0f;
                    int x = Math.round(166.0f + f * col + (f - 24.0f) / 2.0f);
                    int y = 26 + row * 38;
                    cir.setReturnValue(new int[]{x, y, 24, 24});
                } else {
                    float f = this.w / 4.0f;
                    int x = Math.round(f * col + (f - 24.0f) / 2.0f);
                    int y = (row == 0) ? 96 : (196 + (row - 1) * 38);
                    cir.setReturnValue(new int[]{x, y, 24, 24});
                }
            }
        }
    }
}

