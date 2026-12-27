package Evelyn.client.mod.modules.impl.render.knife;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.lang.reflect.Method;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup.RenderSetupBuilder;
import net.minecraft.resources.Identifier;

final class KnifeShader {
   private static final RenderPipeline SOLID = pipeline("knife", false, false);
   private static final RenderPipeline FLOW = pipeline("knife_flow", true, false);
   private static final RenderPipeline GLASS = pipeline("knife_glass", false, true);
   private static Boolean works;
   private static Method create;
   private static Object iris;
   private static Method packInUse;
   private static Method shadowPass;

   private KnifeShader() {
   }

   private static RenderPipeline pipeline(String text, boolean isFlow, boolean isGlass) {
      Identifier id = Identifier.fromNamespaceAndPath("flower", "core/knife");
      Builder builder2 = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/" + text))
         .withVertexShader(id)
         .withFragmentShader(id)
         .withUniform("DynamicTransforms", UniformType.UNIFORM_BUFFER)
         .withUniform("Projection", UniformType.UNIFORM_BUFFER)
         .withUniform("Globals", UniformType.UNIFORM_BUFFER)
         .withSampler("Sampler0")
         .withSampler("Sampler2")
         .withSampler("SurfaceSampler")
         .withSampler("NormalSampler")
         .withShaderDefine("CUTOUT", isGlass ? 0.01F : 0.1F)
         .withVertexFormat(DefaultVertexFormat.ENTITY, Mode.QUADS)
         .withCull(false);
      if (isFlow) {
         builder2.withShaderDefine("FLOW").withSampler("MaskSampler").withSampler("PatternSampler");
      }

      if (isGlass) {
         builder2.withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false));
      } else {
         builder2.withDepthStencilState(DepthStencilState.DEFAULT);
      }

      return builder2.build();
   }

   static boolean usable() {
      if (works == null) {
         try {
            create = RenderType.class.getDeclaredMethod("create", String.class, RenderSetup.class);
            create.setAccessible(true);
            works = RenderSystem.getDevice().precompilePipeline(SOLID).isValid()
               && RenderSystem.getDevice().precompilePipeline(FLOW).isValid()
               && RenderSystem.getDevice().precompilePipeline(GLASS).isValid();
         } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            works = false;
         }
      }

      return works && !shaderPack();
   }

   static boolean shadows() {
      try {
         return iris != null && (Boolean)shadowPass.invoke(iris);
      } catch (ReflectiveOperationException error) {
         return false;
      }
   }

   static boolean shaderPack() {
      try {
         return iris != null && (Boolean)packInUse.invoke(iris);
      } catch (ReflectiveOperationException error) {
         return true;
      }
   }

   static RenderType type(Identifier id4, Identifier id5, Identifier id3, Identifier id, Identifier id2, boolean isGlass) {
      boolean hasFlowTextures = id != null && id2 != null && !isGlass;
      RenderSetupBuilder renderSetupBuilder = RenderSetup.builder(isGlass ? GLASS : (hasFlowTextures ? FLOW : SOLID))
         .withTexture("Sampler0", id4)
         .withTexture("SurfaceSampler", id5)
         .withTexture("NormalSampler", id3)
         .useLightmap();
      if (hasFlowTextures) {
         renderSetupBuilder.withTexture("MaskSampler", id).withTexture("PatternSampler", id2);
      }

      try {
         return (RenderType)create.invoke(null, "evelyn_knife", renderSetupBuilder.createRenderSetup());
      } catch (ReflectiveOperationException error) {
         throw new IllegalStateException(error);
      }
   }

   static {
      try {
         Class type2 = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
         packInUse = type2.getMethod("isShaderPackInUse");
         shadowPass = type2.getMethod("isRenderingShadowPass");
         iris = type2.getMethod("getInstance").invoke(null);
      } catch (ReflectiveOperationException | LinkageError error2) {
         iris = null;
      }
   }
}
