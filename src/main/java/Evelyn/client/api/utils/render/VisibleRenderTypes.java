package Evelyn.client.api.utils.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderSetup.RenderSetupBuilder;

public final class VisibleRenderTypes {
   private static final Map<VisibleRenderTypes.Key, RenderType> TYPES = new LinkedHashMap<VisibleRenderTypes.Key, RenderType>(
      2048, 0.75F, true
   ) {
      @Override
      protected boolean removeEldestEntry(Entry<VisibleRenderTypes.Key, RenderType> eldest) {
         return this.size() > 4096;
      }
   };
   private static long nextTypeId;

   private VisibleRenderTypes() {
   }

   public static RenderType apply(RenderType original) {
      return apply(original, true, -1);
   }

   public static RenderType apply(RenderType original, boolean visible, int color) {
      if (original instanceof PresentationRenderType presentation) {
         original = presentation.original;
      }

      return !visible && color == -1
         ? original
         : TYPES.computeIfAbsent(
            new VisibleRenderTypes.Key(original, visible, color),
            key -> {
               RenderType type = key.original;
               RenderSetup base = type.state;
               boolean translucent = key.color >>> 24 < 255;
               RenderPipeline pipeline = OverlayDepth.presentationPipeline(type.pipeline(), key.visible, translucent);
               RenderSetupBuilder builder = RenderSetup.builder(pipeline)
                  .setTextureTransform(base.textureTransform)
                  .setOutputTarget(base.outputTarget)
                  .setLayeringTransform(base.layeringTransform)
                  .setOutline(base.outlineProperty)
                  .bufferSize(base.bufferSize);
               if (base.useLightmap) {
                  builder.useLightmap();
               }

               if (base.useOverlay) {
                  builder.useOverlay();
               }

               if (base.affectsCrumbling) {
                  builder.affectsCrumbling();
               }

               if (base.sortOnUpload || translucent) {
                  builder.sortOnUpload();
               }

               base.textures.forEach((name, binding) -> builder.withTexture(name, binding.location(), binding.sampler()));
               return new PresentationRenderType("flower_entity_" + nextTypeId++, builder.createRenderSetup(), color, visible, type);
            }
         );
   }

   private record Key(RenderType original, boolean visible, int color) {
   }
}
