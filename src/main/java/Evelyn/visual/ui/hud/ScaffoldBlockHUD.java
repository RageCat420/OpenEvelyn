package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.modules.movement.Scaffold;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.ui.UiTheme;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

public final class ScaffoldBlockHUD extends EpsilonHudModule {
   public static final ScaffoldBlockHUD INSTANCE = new ScaffoldBlockHUD();
   private static final Paint BLOCK_PAINT = new Paint().setAntiAlias(false);
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.6,
         0.05
      )
   );
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(UiTheme.withAlpha(UiTheme.SURFACE, 174), true), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            4.0,
            0.0,
            14.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get())
   );
   public final EnumSetting<HudRenderUtil.BorderMode> borderMode = this.add(
      new EnumSetting<>("Border Mode", HudRenderUtil.BorderMode.Single).visibleWhen(this.border::get)
   );
   public final ColorSetting borderColor = this.add(
      new ColorSetting("Border Color", new Color(75, 155, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Single))
   );
   public final ColorSetting borderStart = this.add(
      new ColorSetting("Border Start", new Color(66, 225, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   public final ColorSetting borderEnd = this.add(
      new ColorSetting("Border End", new Color(126, 92, 255), false)
         .visibleWhen(() -> this.border.get() && this.borderMode.is(HudRenderUtil.BorderMode.Gradient))
   );
   private float visibility;
   private float displayedCount;
   private float displayedOutline = 1.0F;
   private long lastFrame;
   private long observedBlockCountSession = Long.MIN_VALUE;
   private int initialCount;

   private ScaffoldBlockHUD() {
      super("Scaffold Block HUD", 500, 760, 70.0F, 20.0F);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (this.noPlayer()) {
         this.visibility = 0.0F;
      } else {
         int blockCount = Math.max(0, Scaffold.INSTANCE.getBlockCount());
         boolean enabled = Scaffold.INSTANCE.isEnabled();
         long blockCountSession = Scaffold.INSTANCE.getBlockCountSession();
         if (enabled && this.observedBlockCountSession != blockCountSession) {
            this.observedBlockCountSession = blockCountSession;
            this.initialCount = Math.max(0, Scaffold.INSTANCE.getInitialBlockCount());
            this.displayedCount = blockCount;
            this.displayedOutline = 1.0F;
         } else if (enabled && this.initialCount <= 0 && blockCount > 0) {
            this.initialCount = blockCount;
            this.displayedOutline = 1.0F;
         }

         boolean active = enabled && blockCount > 0;
         long now = System.currentTimeMillis();
         float lastFrame2 = this.lastFrame == 0L
            ? 0.05F
            : Math.min(0.1F, (float)(now - this.lastFrame) / 1000.0F);
         this.lastFrame = now;
         this.visibility = this.visibility
            + ((active ? 1.0F : 0.0F) - this.visibility)
               * Math.min(1.0F, lastFrame2 * 12.0F);
         this.displayedCount = this.displayedCount
            + (blockCount - this.displayedCount) * Math.min(1.0F, lastFrame2 * 10.0F);
         float initialCount2 = this.initialCount <= 0
            ? 0.0F
            : HudRenderUtil.clamp((float)blockCount / this.initialCount, 0.0F, 1.0F);
         this.displayedOutline = this.displayedOutline
            + (initialCount2 - this.displayedOutline) * Math.min(1.0F, lastFrame2 * 9.0F);
         if (active || !(this.visibility < 0.01F)) {
            float scaleValue = this.scale.get().floatValue();
            String text2 = Integer.toString(Math.max(0, Math.round(this.displayedCount)));
            float countFontSize = 9.0F * scaleValue;
            float labelFontSize = 6.8F * scaleValue;
            float lineHeight = 20.0F * scaleValue;
            float panelHeight = 22.0F * scaleValue;
            float panelWidth = 29.0F * scaleValue + SkijaUi.boldTextWidth(text2, countFontSize) + SkijaUi.textWidth("BLOCKS", labelFontSize);
            float panelX = this.renderX(event, panelWidth);
            float panelY = this.renderY(event, panelHeight);
            this.updateBounds(panelWidth, panelHeight);
            float fade = 1.0F
               - (float)Math.pow(
                  1.0F - HudRenderUtil.clamp(this.visibility, 0.0F, 1.0F),
                  3.0
               );
            float animatedWidth = Math.max(2.0F, panelWidth * fade);
            float surfaceX = panelX + (panelWidth - animatedWidth) * 0.5F;
            float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, panelHeight * 0.5F);
            float contentX = panelX + 1.0F * scaleValue;
            float contentY = panelY + 1.0F * scaleValue;
            if (this.background.get()) {
               int argb2 = this.backgroundColor.argb();
               int backgroundAlpha = Math.round((argb2 >>> 24 & 0xFF) * fade);
               HudRenderUtil.coloredSurface(event.canvas(), surfaceX, panelY, animatedWidth, panelHeight, borderRadiusValue, backgroundAlpha << 24 | argb2 & 16777215, HudFusionManager.Edges.NONE);
            }

            if (!(fade < 0.12F)) {
               int fadeAlpha = Math.round(255.0F * fade);
               if (this.border.get()) {
                  HudRenderUtil.border(
                     event.canvas(),
                     surfaceX,
                     panelY,
                     animatedWidth,
                     panelHeight,
                     borderRadiusValue,
                     1.35F * scaleValue,
                     this.displayedOutline,
                     this.borderMode.get(),
                     this.borderColor.argb(),
                     this.borderStart.argb(),
                     this.borderEnd.argb(),
                     fadeAlpha
                  );
               }

               this.drawBlockTexture(
                  event.canvas(),
                  Scaffold.INSTANCE.getPlacementStack(),
                  contentX + 3.0F * scaleValue,
                  contentY + 2.0F * scaleValue,
                  16.0F * scaleValue,
                  fadeAlpha
               );
               float countTextX = contentX + 22.0F * scaleValue;
               SkijaUi.boldText(event.canvas(), text2, countTextX, contentY, lineHeight, UiTheme.withAlpha(UiTheme.TEXT, fadeAlpha), countFontSize);
               float labelX = countTextX + 3.0F * scaleValue + SkijaUi.boldTextWidth(text2, countFontSize);
               SkijaUi.text(event.canvas(), "BLOCKS", labelX, contentY, lineHeight, UiTheme.withAlpha(UiTheme.TEXT_FAINT, fadeAlpha), labelFontSize);
            }
         }
      }
   }

   private void drawBlockTexture(Canvas canvas, ItemStack stack, float x, float y, float size, int alpha) {
      if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
         BlockState state2 = blockItem.getBlock().defaultBlockState();
         TextureAtlasSprite textureAtlasSprite = this.mc.getModelManager().getBlockStateModelSet().getParticleMaterial(state2).sprite();

         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(textureAtlasSprite.atlasLocation())) {
            if (borrowedImage == null) {
               return;
            }

            float width = textureAtlasSprite.getU0() * borrowedImage.image().getWidth();
            float height = textureAtlasSprite.getV0() * borrowedImage.image().getHeight();
            float width2 = (textureAtlasSprite.getU1() - textureAtlasSprite.getU0()) * borrowedImage.image().getWidth();
            float height2 = (textureAtlasSprite.getV1() - textureAtlasSprite.getV0()) * borrowedImage.image().getHeight();
            BLOCK_PAINT.setAlpha(alpha);
            canvas.drawImageRect(
               borrowedImage.image(), Rect.makeXYWH(width, height, width2, height2), Rect.makeXYWH(x, y, size, size), SamplingMode.DEFAULT, BLOCK_PAINT, true
            );
         } finally {
            BLOCK_PAINT.setAlpha(255);
         }
      }
   }

   @Override
   public int editorColor() {
      return UiTheme.accent();
   }
}
