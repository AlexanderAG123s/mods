package com.djnightclub.client.render;

import com.djnightclub.screen.ScreenContent;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.ShaderInstance;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.resources.ResourceLocation;

public final class ScreenRenderTypes extends RenderType {
   public static volatile ShaderInstance chromaShader;
   private static final Map<ScreenRenderTypes.Key, RenderType> CACHE = new HashMap<>();

   private ScreenRenderTypes() {
      super("dj_nightclub_unused", DefaultVertexFormat.POSITION, Mode.QUADS, 0, false, false, () -> {
      }, () -> {
      });
   }

   public static RenderType of(ResourceLocation texture, ScreenContent c) {
      if (c.chroma() != 0 && chromaShader != null) {
         if (CACHE.size() > 512) {
            CACHE.clear();
         }

         return (RenderType)CACHE.computeIfAbsent(new ScreenRenderTypes.Key(texture, c.chroma(), c.chromaColor(), c.chromaTolerance()), ScreenRenderTypes::create);
      } else {
         return RenderType.text(texture);
      }
   }

   public static boolean transparent(ScreenContent c) {
      return c.chroma() != 0 && c.chromaColor() == -1 && chromaShader != null && c.mode().media();
   }

   private static RenderType create(ScreenRenderTypes.Key k) {
      RenderType.CompositeState compositestate = CompositeState.builder().setShaderState(new ScreenRenderTypes.ChromaShaderState(k)).setTextureState(new RenderStateShard.TextureStateShard(k.texture, false, false)).setTransparencyState(TRANSLUCENT_TRANSPARENCY).setLightmapState(LIGHTMAP).createCompositeState(false);
      return RenderType.create("dj_nightclub_screen_chroma", DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP, Mode.QUADS, 1536, false, true, compositestate);
   }

   public static void clear() {
      CACHE.clear();
   }

   private static final class ChromaShaderState extends RenderStateShard.ShaderStateShard {
      private final ScreenRenderTypes.Key key;

      ChromaShaderState(ScreenRenderTypes.Key key) {
         super(() -> {
            return ScreenRenderTypes.chromaShader;
         });
         this.key = key;
      }

      public void setupRenderState() {
         super.setupRenderState();
         ShaderInstance shaderinstance = ScreenRenderTypes.chromaShader;
         if (shaderinstance != null) {
            if (this.key.chroma == 2) {
               shaderinstance.safeGetUniform("KeyColor").set(0.0F, 0.2F, 1.0F);
            } else {
               shaderinstance.safeGetUniform("KeyColor").set(0.0F, 1.0F, 0.1F);
            }

            if (this.key.color == -1) {
               shaderinstance.safeGetUniform("ReplaceColor").set(0.0F, 0.0F, 0.0F, 0.0F);
            } else {
               shaderinstance.safeGetUniform("ReplaceColor").set((float)(this.key.color >> 16 & 255) / 255.0F, (float)(this.key.color >> 8 & 255) / 255.0F, (float)(this.key.color & 255) / 255.0F, 1.0F);
            }

            shaderinstance.safeGetUniform("Tolerance").set(0.02F + (float)this.key.tolerance / 100.0F * 0.36F);
         }
      }
   }

   private static record Key(ResourceLocation texture, int chroma, int color, int tolerance) {
   }
}
