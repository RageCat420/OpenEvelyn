package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.pipeline.RenderPipeline.Builder;
import com.mojang.blaze3d.pipeline.RenderPipeline.Snippet;
import com.mojang.blaze3d.pipeline.RenderPipeline.UniformDescription;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.render.pip.PictureInPictureRenderer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.client.renderer.state.gui.GuiRenderState;
import net.minecraft.resources.Identifier;

public final class NativeGuiPostRenderer extends PictureInPictureRenderer<NativeGuiPostState> {
   private final List<RenderTarget> snapshots = new ArrayList<>();
   private RenderPipeline preserveAlpha;
   private int cursor;

   public NativeGuiPostRenderer(BufferSource source) {
      super(source);
   }

   public void prepare(NativeGuiPostState state, GuiRenderState gui, int scale) {
      RenderTarget output = state.render().get();
      int index = this.cursor++;

      while (this.snapshots.size() <= index) {
         this.snapshots.add(null);
      }

      RenderTarget target = this.snapshots.get(index);
      int width = (state.x1() - state.x0()) * scale;
      int height = (state.y1() - state.y0()) * scale;
      if (target == null) {
         target = new TextureTarget("FlowerClient GUI effect " + index, width, height, false);
         this.snapshots.set(index, target);
      } else if (target.width != width || target.height != height) {
         target.resize(width, height);
      }

      GuiTextureCrop crop = GuiTextureCrop.of(state.x0(), state.y0(), state.x1(), state.y1(), scale, output.width, output.height);
      CommandEncoder encoder = RenderSystem.getDevice().createCommandEncoder();
      encoder.clearColorTexture(target.getColorTexture(), 0);
      if (crop.width() > 0 && crop.height() > 0) {
         encoder.copyTextureToTexture(
            output.getColorTexture(),
            target.getColorTexture(),
            0,
            crop.destinationX(),
            crop.destinationY(),
            crop.sourceX(),
            crop.sourceY(),
            crop.width(),
            crop.height()
         );
      }

      gui.addBlitToCurrentLayer(
         new BlitRenderState(
            state.preserveAlpha() ? this.alphaPreservingPipeline() : RenderPipelines.GUI_TEXTURED,
            TextureSetup.singleTexture(target.getColorTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.NEAREST)),
            state.pose(),
            state.x0(),
            state.y0(),
            state.x1(),
            state.y1(),
            0.0F,
            1.0F,
            1.0F,
            0.0F,
            -1,
            state.scissorArea(),
            state.bounds()
         )
      );
   }

   private RenderPipeline alphaPreservingPipeline() {
      if (this.preserveAlpha != null) {
         return this.preserveAlpha;
      }

      RenderPipeline base = RenderPipelines.GUI_TEXTURED;
      Builder builder = RenderPipeline.builder(new Snippet[0])
         .withLocation(Identifier.fromNamespaceAndPath("flower", "pipeline/gui_post_alpha"))
         .withVertexShader(base.getVertexShader())
         .withFragmentShader(base.getFragmentShader())
         .withVertexFormat(base.getVertexFormat(), base.getVertexFormatMode())
         .withCull(false)
         .withDepthStencilState(Optional.ofNullable(base.getDepthStencilState()))
         .withColorTargetState(
            new ColorTargetState(new BlendFunction(SourceFactor.SRC_ALPHA, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE))
         );

      for (UniformDescription uniform : base.getUniforms()) {
         builder.withUniform(uniform.name(), uniform.type());
      }

      for (String sampler : base.getSamplers()) {
         builder.withSampler(sampler);
      }

      for (String define : base.getShaderDefines().flags()) {
         builder.withShaderDefine(define);
      }

      this.preserveAlpha = builder.build();
      return this.preserveAlpha;
   }

   public void endFrame() {
      while (this.snapshots.size() > this.cursor) {
         RenderTarget target = this.snapshots.removeLast();
         if (target != null) {
            target.destroyBuffers();
         }
      }

      this.cursor = 0;
   }

   public Class<NativeGuiPostState> getRenderStateClass() {
      return NativeGuiPostState.class;
   }

   protected void renderToTexture(NativeGuiPostState state, PoseStack pose) {
      throw new IllegalStateException("Effect preparation owns its render targets");
   }

   protected String getTextureLabel() {
      return "FlowerClient post effect";
   }

   public void close() {
      this.snapshots.stream().filter(Objects::nonNull).forEach(RenderTarget::destroyBuffers);
      this.snapshots.clear();
      super.close();
   }
}
