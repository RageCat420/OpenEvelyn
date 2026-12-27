package Evelyn.visual.render;

import java.util.List;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;
import net.minecraft.client.renderer.state.gui.GuiRenderState;

public final class OverlayGuiRenderer extends GuiRenderer {
   public OverlayGuiRenderer(GuiRenderState guiRenderState, BufferSource bufferSource, SubmitNodeCollector submitNodeCollector, FeatureRenderDispatcher featureRenderDispatcher) {
      super(guiRenderState, bufferSource, submitNodeCollector, featureRenderDispatcher, List.of());
   }
}
