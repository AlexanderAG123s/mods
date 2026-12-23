package com.sammwy.retrocraftcinebloco.mixin;

import com.mojang.blaze3d.systems.RenderSystem;
import com.sammwy.retrocraftcinebloco.client.peraos.PeraEvoApp;
import com.sammwy.retrocraftcinebloco.client.peraos.PeraEvoPlayerApp;
import com.sammwy.retrocraftcinebloco.client.peraos.PeraGramApp;
import com.sammwy.retrocraftcinebloco.client.peraos.PeraPhoneApp;
import dev.cinebloco.client.peraos.App;
import dev.cinebloco.client.peraos.Mola;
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

@Mixin(value = PeraOS.class, priority = 500, remap = false)
public abstract class PeraOSMixin {

    @Mutable
    @Shadow
    private List<String> grade;

    @Shadow
    public boolean tablet;

    @Shadow
    public int w;

    @Shadow
    public int h;

    @Shadow
    private App app;

    @Shadow
    public abstract void registrar(App app);

    @Shadow
    public abstract void trocarPara(String id, java.util.function.Consumer<App> aoAbrir);

    // =========================================================================
    // HOME SCREEN MULTI-PAGE SLIDING SYSTEM (Page 0 & Page 1 with Mola Physics)
    // =========================================================================
    private static int homePageIndex = 0; // 0 = Main Page, 1 = Secondary Page
    private static final Mola homePageMola = new Mola(0.28f, 0.85f, 0f);
    private static int touchStartX = 0;
    private static int touchStartY = 0;
    private static boolean touchDragging = false;

    // Page 0: Exactly 8 primary apps, perfectly spaced around the PeraCine video widget!
    private static final List<String> PAGE_0_APPS = List.of(
        "controle", "transmitir", "ajustes", "relogio",
        "telefone", "peragram", "perachat", "perashop"
    );

    @Inject(method = "<init>", at = @At("RETURN"))
    private void retrocraft$onInit(Tela.Modelo modelo, CallbackInfo ci) {
        try {
            boolean hasAdmin = com.sammwy.retrocraftcinebloco.tournament.EvoClientPermissions.hasAdminApp();
            if (hasAdmin) {
                this.registrar(new PeraEvoApp());
            }
            this.registrar(new PeraEvoPlayerApp());
            this.registrar(new PeraPhoneApp());
            this.registrar(new PeraGramApp());
            this.registrar(new com.sammwy.retrocraftcinebloco.client.peraos.PeraChatApp());
            this.registrar(new com.sammwy.retrocraftcinebloco.client.peraos.PeraShopApp());
            this.registrar(new com.sammwy.retrocraftcinebloco.client.peraos.PeraTradeApp());
            this.registrar(new com.sammwy.retrocraftcinebloco.client.peraos.HashNetApp());
            if (this.grade != null) {
                List<String> updated = new ArrayList<>(this.grade);
                if (hasAdmin) {
                    if (!updated.contains("evo")) {
                        updated.add("evo");
                    }
                } else {
                    updated.remove("evo");
                }
                if (!updated.contains("evoplayer")) {
                    updated.add("evoplayer");
                }
                if (!updated.contains("telefone")) {
                    updated.add("telefone");
                }
                if (!updated.contains("peragram")) {
                    updated.add("peragram");
                }
                if (!updated.contains("perachat")) {
                    updated.add("perachat");
                }
                if (!updated.contains("perashop")) {
                    updated.add("perashop");
                }
                if (!updated.contains("peratrade")) {
                    updated.add("peratrade");
                }
                if (!updated.contains("hashnet")) {
                    updated.add("hashnet");
                }
                this.grade = updated;
            }
        } catch (Throwable ignored) {
        }
    }

    /**
     * Calculates icon positions dynamically based on home screen page and Mola physics.
     */
    @Inject(method = "icone(Ljava/lang/String;)[I", at = @At("HEAD"), cancellable = true)
    private void retrocraft$onIcone(String id, CallbackInfoReturnable<int[]> cir) {
        if (this.grade != null && this.grade.contains(id)) {
            if (this.tablet) {
                int idx = this.grade.indexOf(id);
                int col = idx % 4;
                int row = idx / 4;
                float f = (this.w - 166 - 8) / 4.0f;
                int x = Math.round(166.0f + f * col + (f - 24.0f) / 2.0f);
                int y = 26 + row * 38;
                cir.setReturnValue(new int[]{x, y, 24, 24});
                return;
            }

            float pageOffset = homePageMola.get();
            float f = this.w / 4.0f;

            if (PAGE_0_APPS.contains(id)) {
                // Page 0 (Home Essentials & Media Player)
                int p0Idx = PAGE_0_APPS.indexOf(id);
                int col = p0Idx % 4;
                int row = p0Idx / 4;
                int baseX = Math.round(f * col + (f - 24.0f) / 2.0f);
                int y = (row == 0) ? 96 : 196;
                int finalX = Math.round(baseX + pageOffset);

                if (finalX < -30 || finalX > this.w + 10) {
                    cir.setReturnValue(null);
                } else {
                    cir.setReturnValue(new int[]{finalX, y, 24, 24});
                }
            } else {
                // Page 1 (Finance, Gaming & Secondary Apps: PeraTrade, EVO, EvoPlayer, etc.)
                int p1Idx = 0;
                for (String gId : this.grade) {
                    if (gId.equals(id)) break;
                    if (!PAGE_0_APPS.contains(gId)) p1Idx++;
                }
                int col = p1Idx % 4;
                int row = p1Idx / 4;
                int baseX = Math.round(f * col + (f - 24.0f) / 2.0f);
                int y = 56 + row * 48; // Spaced cleanly without any overlap
                int finalX = Math.round(baseX + this.w + pageOffset);

                if (finalX < -30 || finalX > this.w + 10) {
                    cir.setReturnValue(null);
                } else {
                    cir.setReturnValue(new int[]{finalX, y, 24, 24});
                }
            }
        }
    }

    /**
     * Slides the top clock widget smoothly with Page 0.
     */
    @Inject(method = "widgetRelogio()[I", at = @At("RETURN"), cancellable = true)
    private void retrocraft$onWidgetRelogio(CallbackInfoReturnable<int[]> cir) {
        if (!this.tablet) {
            int[] rect = cir.getReturnValue();
            if (rect != null) {
                int[] offsetRect = new int[]{rect[0] + Math.round(homePageMola.get()), rect[1], rect[2], rect[3]};
                cir.setReturnValue(offsetRect);
            }
        }
    }

    /**
     * Slides the PeraCine video player widget smoothly with Page 0.
     */
    @Inject(method = "widgetPerto()[I", at = @At("RETURN"), cancellable = true)
    private void retrocraft$onWidgetPerto(CallbackInfoReturnable<int[]> cir) {
        if (!this.tablet) {
            int[] rect = cir.getReturnValue();
            if (rect != null) {
                int[] offsetRect = new int[]{rect[0] + Math.round(homePageMola.get()), rect[1], rect[2], rect[3]};
                cir.setReturnValue(offsetRect);
            }
        }
    }

    /**
     * Fix Yellow / Amber shader color tint bug.
     * Ensures clean pure white shader color state is restored before PeraOS renders.
     */
    @Inject(method = "desenhar(Ldev/cinebloco/client/peraos/Tela;IIF)V", at = @At("HEAD"))
    private void retrocraft$onDesenhar(Tela tela, int mx, int my, float partialTick, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        try {
            com.sammwy.retrocraftcinebloco.client.call.CallClientManager callMgr =
                    com.sammwy.retrocraftcinebloco.client.call.CallClientManager.get();
            if (callMgr.shouldAutoOpenPhone()) {
                callMgr.consumeAutoOpenPhone();
                if (!(this.app instanceof PeraPhoneApp)) {
                    this.trocarPara("telefone", null);
                }
            }
        } catch (Throwable ignored) {
        }
    }

    @Inject(method = "fundo(Ldev/cinebloco/client/peraos/Tela;IIF)V", at = @At("HEAD"))
    private void retrocraft$onFundo(Tela tela, int mx, int my, float p, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Inject(method = "inicio(Ldev/cinebloco/client/peraos/Tela;II)V", at = @At("HEAD"))
    private void retrocraft$onInicio(Tela tela, int mx, int my, CallbackInfo ci) {
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        if (this.grade != null) {
            boolean hasAdmin = com.sammwy.retrocraftcinebloco.tournament.EvoClientPermissions.hasAdminApp();
            boolean inGrade = this.grade.contains("evo");
            if (hasAdmin && !inGrade) {
                this.registrar(new PeraEvoApp());
                List<String> updated = new ArrayList<>(this.grade);
                updated.add("evo");
                this.grade = updated;
            } else if (!hasAdmin && inGrade) {
                List<String> updated = new ArrayList<>(this.grade);
                updated.remove("evo");
                this.grade = updated;
            }
        }
    }

    /**
     * Renders modern iOS-style page indicator dots above the dock on the phone.
     */
    @Inject(method = "inicio(Ldev/cinebloco/client/peraos/Tela;II)V", at = @At("RETURN"))
    private void retrocraft$onInicioEnd(Tela tela, int mx, int my, CallbackInfo ci) {
        if (!this.tablet) {
            if (!touchDragging) {
                homePageMola.alvo(-homePageIndex * this.w);
            }

            int dotY = 236;
            int dotSpacing = 4;
            int dotH = 4;
            int pillW = 12;
            int circleW = 4;
            int totalW = pillW + circleW + dotSpacing; // 20px
            int startX = (this.w - totalW) / 2;

            if (homePageIndex == 0) {
                tela.arred(startX, dotY, pillW, dotH, 2, 0xEEFFFFFF);
                tela.arred(startX + pillW + dotSpacing, dotY, circleW, dotH, 2, 0x55FFFFFF);
            } else {
                tela.arred(startX, dotY, circleW, dotH, 2, 0x55FFFFFF);
                tela.arred(startX + circleW + dotSpacing, dotY, pillW, dotH, 2, 0xEEFFFFFF);
            }
        }
    }

    /**
     * Allows mouse wheel scrolling on the home screen to switch smoothly between pages.
     */
    @Inject(method = "rolou(IID)Z", at = @At("HEAD"), cancellable = true)
    private void retrocraft$onRolou(int mx, int my, double amount, CallbackInfoReturnable<Boolean> cir) {
        if (this.app == null && !this.tablet) {
            if (amount < 0 && homePageIndex == 0) {
                homePageIndex = 1;
                homePageMola.alvo(-this.w);
                cir.setReturnValue(true);
            } else if (amount > 0 && homePageIndex == 1) {
                homePageIndex = 0;
                homePageMola.alvo(0f);
                cir.setReturnValue(true);
            }
        }
    }

    /**
     * Captures initial touch coordinates and dot button taps on the home screen.
     */
    @Inject(method = "apertou(II)V", at = @At("HEAD"))
    private void retrocraft$onApertou(int mx, int my, CallbackInfo ci) {
        if (this.app == null && !this.tablet) {
            touchStartX = mx;
            touchStartY = my;
            touchDragging = false;

            // Direct tap on page indicator dots
            int dotY = 236;
            if (my >= dotY - 5 && my <= dotY + 9) {
                int totalW = 20;
                int startX = (this.w - totalW) / 2;
                if (mx >= startX - 4 && mx < startX + 10) {
                    homePageIndex = 0;
                    homePageMola.alvo(0f);
                } else if (mx >= startX + 10 && mx <= startX + totalW + 4) {
                    homePageIndex = 1;
                    homePageMola.alvo(-this.w);
                }
            }
        }
    }

    /**
     * Implements real-time spring dragging across the home screen with physical finger feedback.
     */
    @Inject(method = "arrastou(II)V", at = @At("HEAD"))
    private void retrocraft$onArrastou(int mx, int my, CallbackInfo ci) {
        if (this.app == null && !this.tablet) {
            int dx = mx - touchStartX;
            int dy = my - touchStartY;
            if (Math.abs(dx) > 4 && Math.abs(dx) > Math.abs(dy)) {
                touchDragging = true;
                homePageMola.segurar(-homePageIndex * this.w + dx);
            }
        }
    }

    /**
     * Handles gesture release on the home screen, sliding smoothly to the target page with spring bounce.
     */
    @Inject(method = "soltou(II)V", at = @At("HEAD"))
    private void retrocraft$onSoltou(int mx, int my, CallbackInfo ci) {
        if (this.app == null && !this.tablet && touchDragging) {
            int dx = mx - touchStartX;
            if (dx < -25 && homePageIndex == 0) {
                homePageIndex = 1;
            } else if (dx > 25 && homePageIndex == 1) {
                homePageIndex = 0;
            }
            homePageMola.alvo(-homePageIndex * this.w);
            touchDragging = false;
        }
    }
}
