package Evelyn.visual.ui.hud;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;

public abstract class EpsilonHudModule extends Module {
   public final IntSetting opacity = this.add(new IntSetting("Opacity", 100, 0, 100, 1));
   public final IntSetting xPosition;
   public final IntSetting yPosition;
   private final float defaultWidth;
   private final float defaultHeight;
   private float renderedWidth;
   private float renderedHeight;

   protected EpsilonHudModule(String text, int defaultX, int x, float yaw, float defaultHeight) {
      this(text, Category.RENDER, defaultX, x, yaw, defaultHeight);
   }

   protected EpsilonHudModule(String text, Category category2, int defaultX, int defaultY, float initialWidth, float initialHeight) {
      super(text, category2);
      this.defaultWidth = initialWidth;
      this.defaultHeight = initialHeight;
      this.renderedWidth = initialWidth;
      this.renderedHeight = initialHeight;
      this.xPosition = this.add(new IntSetting("X Position", defaultX, 0, 1000, 1));
      this.yPosition = this.add(new IntSetting("Y Position", defaultY, 0, 1000, 1));
   }

   @Listen
   private void renderOpacityLayer(Render2DEvent event) {
      if (this.usesSharedOpacityLayer()) {
         int opacityAlpha2 = this.opacityAlpha();
         if (opacityAlpha2 >= 255) {
            this.renderHud(event);
         } else {
            Canvas canvas2 = event.canvas();
            int saveCount = canvas2.saveLayerAlpha(null, Math.max(0, opacityAlpha2));

            try {
               this.renderHud(event);
            } finally {
               canvas2.restoreToCount(saveCount);
            }
         }
      }
   }

   protected void renderHud(Render2DEvent event) {
   }

   protected boolean usesSharedOpacityLayer() {
      return true;
   }

   public float opacityFactor() {
      return HudRenderUtil.clamp(this.opacity.get().intValue() / 100.0F, 0.0F, 1.0F);
   }

   public int opacityAlpha() {
      return Math.round(this.opacityFactor() * 255.0F);
   }

   public int applyOpacity(int color) {
      int alpha = Math.round((color >>> 24 & 0xFF) * this.opacityFactor());
      return Math.max(0, Math.min(255, alpha)) << 24 | color & 16777215;
   }

   protected final float renderX(Render2DEvent event, float elementWidth) {
      return HudRenderUtil.normalizedPosition(this.xPosition, event.width(), elementWidth);
   }

   protected final float renderY(Render2DEvent event, float elementHeight) {
      return HudRenderUtil.normalizedPosition(this.yPosition, event.height(), elementHeight);
   }

   protected final float renderX(float screenWidth, float elementWidth) {
      return HudRenderUtil.normalizedPosition(this.xPosition, screenWidth, elementWidth);
   }

   protected final float renderY(float screenHeight, float elementHeight) {
      return HudRenderUtil.normalizedPosition(this.yPosition, screenHeight, elementHeight);
   }

   protected final void updateBounds(float width, float height) {
      this.renderedWidth = Math.max(4.0F, width);
      this.renderedHeight = Math.max(4.0F, height);
   }

   public float hudX(float screenWidth) {
      return HudRenderUtil.normalizedPosition(this.xPosition, screenWidth, this.hudWidth(screenWidth));
   }

   public float hudY(float screenHeight) {
      return HudRenderUtil.normalizedPosition(this.yPosition, screenHeight, this.hudHeight(screenHeight));
   }

   public float hudWidth(float screenWidth) {
      return Math.min(
         Math.max(4.0F, this.renderedWidth), Math.max(4.0F, screenWidth - 12.0F)
      );
   }

   public float hudHeight(float screenHeight) {
      return Math.min(
         Math.max(4.0F, this.renderedHeight), Math.max(4.0F, screenHeight - 12.0F)
      );
   }

   public void moveTo(float pixelX, float pixelY, float screenWidth, float screenHeight) {
      HudRenderUtil.setNormalizedPosition(this.xPosition, pixelX, screenWidth, this.hudWidth(screenWidth));
      HudRenderUtil.setNormalizedPosition(this.yPosition, pixelY, screenHeight, this.hudHeight(screenHeight));
   }

   public void resetPosition() {
      this.xPosition.reset();
      this.yPosition.reset();
   }

   protected String originalName() {
      return super.name();
   }

   protected String originalDisplayName() {
      return super.displayName();
   }

   @Override
   public String name() {
      return "NEW " + super.name();
   }

   @Override
   public String displayName() {
      return "NEW " + super.displayName();
   }

   public boolean canDrag() {
      return true;
   }

   @Override
   protected void beforeEnabledStateChange(boolean newState, boolean previousState) {
      if (newState && !(this instanceof LegacyHudModule) && HUD.INSTANCE != null && !HUD.INSTANCE.isEnabled() && ModuleManager.INSTANCE.isInitialized()) {
         HUD.INSTANCE.setEnabled(true);
      }
   }

   public int editorColor() {
      return UiTheme.accent();
   }

   public String editorLabel() {
      return this.name();
   }

   public boolean supportsHudFusion() {
      return false;
   }

   public boolean hudFusionBorderEnabled() {
      return false;
   }

   public boolean hudFusionBackgroundEnabled() {
      return false;
   }

   public HudFusionManager.FusionStyle hudFusionStyle() {
      return null;
   }

   public float hudFusionContentWidth(float screenWidth) {
      return this.hudWidth(screenWidth);
   }

   public float hudFusionContentHeight(float screenHeight) {
      return this.hudHeight(screenHeight);
   }

   protected final float defaultWidth() {
      return this.defaultWidth;
   }

   protected final float defaultHeight() {
      return this.defaultHeight;
   }
}
