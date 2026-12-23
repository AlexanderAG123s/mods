package com.djnightclub.client.lighting;

import com.djnightclub.DJNightclub;
import com.djnightclub.compat.ShaderPacks;
import com.djnightclub.config.DJNightclubConfig;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.IOException;
import java.io.InputStream;
import java.nio.FloatBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix4f;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryStack;

public final class ColoredLightPass {
   private static final ResourceLocation VSH = DJNightclub.id("shaders/program/rgb_light.vsh");
   private static final ResourceLocation FSH = DJNightclub.id("shaders/program/rgb_light.fsh");
   private static int program;
   private static int vao;
   private static boolean failed;
   private static TextureTarget copy;
   private static int uColor;
   private static int uDepth;
   private static int uInvViewProj;
   private static int uViewProj;
   private static int uLightPos;
   private static int uLightColor;
   private static int uLightCount;
   private static int uStrength;
   private static int uShadows;
   private static int uTexel;

   private ColoredLightPass() {
   }

   public static boolean isAvailable() {
      return !failed && DJNightclubConfig.RGB_LIGHTING.get() && !ShaderPacks.active();
   }

   public static void destroy() {
      if (program != 0) {
         GL20.glDeleteProgram(program);
      }

      if (vao != 0) {
         GL30.glDeleteVertexArrays(vao);
      }

      if (copy != null) {
         copy.destroyBuffers();
      }

      program = 0;
      vao = 0;
      copy = null;
      failed = false;
   }

   public static void render(Matrix4f viewRotation) {
      int i = Math.min(ColoredLightManager.count(), DJNightclubConfig.RGB_MAX_LIGHTS.get());
      if (i != 0 && isAvailable()) {
         RenderSystem.assertOnRenderThread();
         if (program != 0 || init()) {
            Minecraft minecraft = Minecraft.getInstance();
            RenderTarget rendertarget = minecraft.getMainRenderTarget();
            int j = rendertarget.width;
            int k = rendertarget.height;
            if (copy == null || copy.width != j || copy.height != k) {
               if (copy != null) {
                  copy.destroyBuffers();
               }

               copy = new TextureTarget(j, k, true, Minecraft.ON_OSX);
            }

            if (rendertarget.isStencilEnabled() && !copy.isStencilEnabled()) {
               copy.enableStencil();
            }

            copy.copyDepthFrom(rendertarget);
            GlStateManager._glBindFramebuffer(36008, rendertarget.frameBufferId);
            GlStateManager._glBindFramebuffer(36009, copy.frameBufferId);
            GlStateManager._glBlitFrameBuffer(0, 0, j, k, 0, 0, j, k, 16384, 9728);
            rendertarget.bindWrite(true);
            int l = GL11.glGetInteger(35725);
            int i1 = GL11.glGetInteger(34229);
            int j1 = GlStateManager._getActiveTexture();
            GlStateManager._activeTexture(33984);
            int k1 = GL11.glGetInteger(32873);
            GlStateManager._activeTexture(33985);
            int l1 = GL11.glGetInteger(32873);
            RenderSystem.disableDepthTest();
            RenderSystem.depthMask(false);
            RenderSystem.disableBlend();
            RenderSystem.disableCull();
            GlStateManager._glUseProgram(program);
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(copy.getColorTextureId());
            GlStateManager._activeTexture(33985);
            GlStateManager._bindTexture(copy.getDepthTextureId());
            GL20.glUniform1i(uColor, 0);
            GL20.glUniform1i(uDepth, 1);
            Matrix4f matrix4f = (new Matrix4f(RenderSystem.getProjectionMatrix())).mul(viewRotation);
            Matrix4f matrix4f1 = (new Matrix4f(matrix4f)).invert();
            MemoryStack memorystack = MemoryStack.stackPush();

            try {
               FloatBuffer floatbuffer = memorystack.mallocFloat(16);
               GL20.glUniformMatrix4fv(uInvViewProj, false, matrix4f1.get(floatbuffer));
               GL20.glUniformMatrix4fv(uViewProj, false, matrix4f.get(floatbuffer));
               FloatBuffer floatbuffer1 = memorystack.mallocFloat(i * 4);
               FloatBuffer floatbuffer2 = memorystack.mallocFloat(i * 4);

               for(int i2 = 0; i2 < i; ++i2) {
                  ColoredLightManager.Light coloredlightmanager$light = ColoredLightManager.get(i2);
                  floatbuffer1.put(coloredlightmanager$light.x).put(coloredlightmanager$light.y).put(coloredlightmanager$light.z).put(coloredlightmanager$light.radius);
                  floatbuffer2.put(coloredlightmanager$light.r).put(coloredlightmanager$light.g).put(coloredlightmanager$light.b).put(coloredlightmanager$light.intensity);
               }

               floatbuffer1.flip();
               floatbuffer2.flip();
               GL20.glUniform4fv(uLightPos, floatbuffer1);
               GL20.glUniform4fv(uLightColor, floatbuffer2);
            } catch (Throwable throwable1) {
               if (memorystack != null) {
                  try {
                     memorystack.close();
                  } catch (Throwable throwable) {
                     throwable1.addSuppressed(throwable);
                  }
               }

               throw throwable1;
            }

            if (memorystack != null) {
               memorystack.close();
            }

            GL20.glUniform1i(uLightCount, i);
            GL20.glUniform1f(uStrength, DJNightclubConfig.RGB_STRENGTH.get().floatValue());
            GL20.glUniform1i(uShadows, DJNightclubConfig.RGB_SHADOWS.get() ? 1 : 0);
            GL20.glUniform2f(uTexel, 1.0F / (float)j, 1.0F / (float)k);
            GL30.glBindVertexArray(vao);
            GL11.glDrawArrays(4, 0, 3);
            GL30.glBindVertexArray(i1);
            GlStateManager._glUseProgram(l);
            GlStateManager._activeTexture(33985);
            GlStateManager._bindTexture(l1);
            GlStateManager._activeTexture(33984);
            GlStateManager._bindTexture(k1);
            GlStateManager._activeTexture(j1);
            RenderSystem.enableCull();
            RenderSystem.depthMask(true);
            RenderSystem.enableDepthTest();
         }
      }
   }

   private static boolean init() {
      try {
         String s = read(VSH);
         String s1 = read(FSH);
         int i = compile(35633, s, "rgb_light.vsh");
         int j = compile(35632, s1, "rgb_light.fsh");
         int k = GL20.glCreateProgram();
         GL20.glAttachShader(k, i);
         GL20.glAttachShader(k, j);
         GL20.glLinkProgram(k);
         GL20.glDeleteShader(i);
         GL20.glDeleteShader(j);
         if (GL20.glGetProgrami(k, 35714) == 0) {
            String s2 = GL20.glGetProgramInfoLog(k, 4096);
            GL20.glDeleteProgram(k);
            throw new IllegalStateException("Error al enlazar el shader de luz RGB: " + s2);
         } else {
            program = k;
            uColor = GL20.glGetUniformLocation(k, "ColorSampler");
            uDepth = GL20.glGetUniformLocation(k, "DepthSampler");
            uInvViewProj = GL20.glGetUniformLocation(k, "InvViewProj");
            uViewProj = GL20.glGetUniformLocation(k, "ViewProj");
            uLightPos = GL20.glGetUniformLocation(k, "LightPos");
            uLightColor = GL20.glGetUniformLocation(k, "LightColor");
            uLightCount = GL20.glGetUniformLocation(k, "LightCount");
            uStrength = GL20.glGetUniformLocation(k, "Strength");
            uShadows = GL20.glGetUniformLocation(k, "Shadows");
            uTexel = GL20.glGetUniformLocation(k, "TexelSize");
            vao = GL30.glGenVertexArrays();
            DJNightclub.LOGGER.info("DJ Nightclub: pase de iluminaci\u00f3n RGB inicializado");
            return true;
         }
      } catch (Exception exception) {
         failed = true;
         DJNightclub.LOGGER.error("DJ Nightclub: la iluminaci\u00f3n RGB se desactiva por un error de shader", exception);
         return false;
      }
   }

   private static String read(ResourceLocation loc) throws IOException {
      Optional<Resource> optional = Minecraft.getInstance().getResourceManager().getResource(loc);
      if (optional.isEmpty()) {
         throw new IOException("No se encuentra " + String.valueOf((Object)loc));
      } else {
         try (InputStream inputstream = ((Resource)optional.get()).open()) {
            return new String(inputstream.readAllBytes(), StandardCharsets.UTF_8);
         }
      }
   }

   private static int compile(int type, String src, String name) {
      int i = GL20.glCreateShader(type);
      GL20.glShaderSource(i, src);
      GL20.glCompileShader(i);
      if (GL20.glGetShaderi(i, 35713) == 0) {
         String s = GL20.glGetShaderInfoLog(i, 4096);
         GL20.glDeleteShader(i);
         throw new IllegalStateException("Error al compilar " + name + ": " + s);
      } else {
         return i;
      }
   }
}
