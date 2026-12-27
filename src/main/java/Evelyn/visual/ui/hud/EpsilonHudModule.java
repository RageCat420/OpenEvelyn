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

   protected EpsilonHudModule(String text, int var2, int var3, float var4, float var5) {
      this(text, Category.RENDER, var2, var3, var4, var5);
   }

   protected EpsilonHudModule(String text, Category category2, int var3, int var4, float var5, float var6) {
      super(text, category2);
      this.defaultWidth = var5;
      this.defaultHeight = var6;
      this.renderedWidth = var5;
      this.renderedHeight = var6;
      this.xPosition = this.add(new IntSetting("X Position", var3, 0, 1000, 1));
      this.yPosition = this.add(new IntSetting("Y Position", var4, 0, 1000, 1));
   }

   @Listen
   private void renderOpacityLayer(Render2DEvent event) {
      if (this.usesSharedOpacityLayer()) {
         int var2 = this.opacityAlpha();
         if (var2 >= 255) {
            this.renderHud(event);
         } else {
            Canvas canvas2 = event.canvas();
            int var4 = canvas2.saveLayerAlpha(null, Math.max(0, var2));

            try {
               this.renderHud(event);
            } finally {
               canvas2.restoreToCount(var4);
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

   public int applyOpacity(int var1) {
      int var2 = Math.round((var1 >>> 24 & 0xFF) * this.opacityFactor());
      return Math.max(0, Math.min(255, var2)) << 24 | var1 & 16777215;
   }

   protected final float renderX(Render2DEvent event, float var2) {
      return HudRenderUtil.normalizedPosition(this.xPosition, event.width(), var2);
   }

   protected final float renderY(Render2DEvent event, float var2) {
      return HudRenderUtil.normalizedPosition(this.yPosition, event.height(), var2);
   }

   protected final float renderX(float var1, float var2) {
      return HudRenderUtil.normalizedPosition(this.xPosition, var1, var2);
   }

   protected final float renderY(float var1, float var2) {
      return HudRenderUtil.normalizedPosition(this.yPosition, var1, var2);
   }

   protected final void updateBounds(float var1, float var2) {
      this.renderedWidth = Math.max(4.0F, var1);
      this.renderedHeight = Math.max(4.0F, var2);
   }

   public float hudX(float var1) {
      return HudRenderUtil.normalizedPosition(this.xPosition, var1, this.hudWidth(var1));
   }

   public float hudY(float var1) {
      return HudRenderUtil.normalizedPosition(this.yPosition, var1, this.hudHeight(var1));
   }

   public float hudWidth(float var1) {
      return Math.min(
         Math.max(4.0F, this.renderedWidth), Math.max(4.0F, var1 - 12.0F)
      );
   }

   public float hudHeight(float var1) {
      return Math.min(
         Math.max(4.0F, this.renderedHeight), Math.max(4.0F, var1 - 12.0F)
      );
   }

   public void moveTo(float var1, float var2, float var3, float var4) {
      HudRenderUtil.setNormalizedPosition(this.xPosition, var1, var3, this.hudWidth(var3));
      HudRenderUtil.setNormalizedPosition(this.yPosition, var2, var4, this.hudHeight(var4));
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
   protected void beforeEnabledStateChange(boolean var1, boolean var2) {
      if (var1 && !(this instanceof LegacyHudModule) && HUD.INSTANCE != null && !HUD.INSTANCE.isEnabled() && ModuleManager.INSTANCE.isInitialized()) {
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

   public float hudFusionContentWidth(float var1) {
      return this.hudWidth(var1);
   }

   public float hudFusionContentHeight(float var1) {
      return this.hudHeight(var1);
   }

   protected final float defaultWidth() {
      return this.defaultWidth;
   }

   protected final float defaultHeight() {
      return this.defaultHeight;
   }
}
