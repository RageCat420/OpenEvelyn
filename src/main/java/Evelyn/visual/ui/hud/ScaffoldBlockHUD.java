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
         int var2 = Math.max(0, Scaffold.INSTANCE.getBlockCount());
         boolean var3 = Scaffold.INSTANCE.isEnabled();
         long var4 = Scaffold.INSTANCE.getBlockCountSession();
         if (var3 && this.observedBlockCountSession != var4) {
            this.observedBlockCountSession = var4;
            this.initialCount = Math.max(0, Scaffold.INSTANCE.getInitialBlockCount());
            this.displayedCount = var2;
            this.displayedOutline = 1.0F;
         } else if (var3 && this.initialCount <= 0 && var2 > 0) {
            this.initialCount = var2;
            this.displayedOutline = 1.0F;
         }

         boolean var6 = var3 && var2 > 0;
         long var7 = System.currentTimeMillis();
         float var9 = this.lastFrame == 0L
            ? 0.05F
            : Math.min(0.1F, (float)(var7 - this.lastFrame) / 1000.0F);
         this.lastFrame = var7;
         this.visibility = this.visibility
            + ((var6 ? 1.0F : 0.0F) - this.visibility)
               * Math.min(1.0F, var9 * 12.0F);
         this.displayedCount = this.displayedCount
            + (var2 - this.displayedCount) * Math.min(1.0F, var9 * 10.0F);
         float var10 = this.initialCount <= 0
            ? 0.0F
            : HudRenderUtil.clamp((float)var2 / this.initialCount, 0.0F, 1.0F);
         this.displayedOutline = this.displayedOutline
            + (var10 - this.displayedOutline) * Math.min(1.0F, var9 * 9.0F);
         if (var6 || !(this.visibility < 0.01F)) {
            float scaleValue = this.scale.get().floatValue();
            String text2 = Integer.toString(Math.max(0, Math.round(this.displayedCount)));
            float var13 = 9.0F * scaleValue;
            float var14 = 6.8F * scaleValue;
            float var15 = 20.0F * scaleValue;
            float var16 = 22.0F * scaleValue;
            float var17 = 29.0F * scaleValue + SkijaUi.boldTextWidth(text2, var13) + SkijaUi.textWidth("BLOCKS", var14);
            float var18 = this.renderX(event, var17);
            float var19 = this.renderY(event, var16);
            this.updateBounds(var17, var16);
            float var20 = 1.0F
               - (float)Math.pow(
                  1.0F - HudRenderUtil.clamp(this.visibility, 0.0F, 1.0F),
                  3.0
               );
            float var21 = Math.max(2.0F, var17 * var20);
            float var22 = var18 + (var17 - var21) * 0.5F;
            float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, var16 * 0.5F);
            float var24 = var18 + 1.0F * scaleValue;
            float var25 = var19 + 1.0F * scaleValue;
            if (this.background.get()) {
               int var26 = this.backgroundColor.argb();
               int var27 = Math.round((var26 >>> 24 & 0xFF) * var20);
               HudRenderUtil.coloredSurface(event.canvas(), var22, var19, var21, var16, borderRadiusValue, var27 << 24 | var26 & 16777215, HudFusionManager.Edges.NONE);
            }

            if (!(var20 < 0.12F)) {
               int var29 = Math.round(255.0F * var20);
               if (this.border.get()) {
                  HudRenderUtil.border(
                     event.canvas(),
                     var22,
                     var19,
                     var21,
                     var16,
                     borderRadiusValue,
                     1.35F * scaleValue,
                     this.displayedOutline,
                     this.borderMode.get(),
                     this.borderColor.argb(),
                     this.borderStart.argb(),
                     this.borderEnd.argb(),
                     var29
                  );
               }

               this.drawBlockTexture(
                  event.canvas(),
                  Scaffold.INSTANCE.getPlacementStack(),
                  var24 + 3.0F * scaleValue,
                  var25 + 2.0F * scaleValue,
                  16.0F * scaleValue,
                  var29
               );
               float var30 = var24 + 22.0F * scaleValue;
               SkijaUi.boldText(event.canvas(), text2, var30, var25, var15, UiTheme.withAlpha(UiTheme.TEXT, var29), var13);
               float var28 = var30 + 3.0F * scaleValue + SkijaUi.boldTextWidth(text2, var13);
               SkijaUi.text(event.canvas(), "BLOCKS", var28, var25, var15, UiTheme.withAlpha(UiTheme.TEXT_FAINT, var29), var14);
            }
         }
      }
   }

   private void drawBlockTexture(Canvas canvas, ItemStack stack, float var3, float var4, float var5, int var6) {
      if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem) {
         BlockState state2 = blockItem.getBlock().defaultBlockState();
         TextureAtlasSprite textureAtlasSprite = this.mc.getModelManager().getBlockStateModelSet().getParticleMaterial(state2).sprite();

         try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(textureAtlasSprite.atlasLocation())) {
            if (borrowedImage == null) {
               return;
            }

            float var11 = textureAtlasSprite.getU0() * borrowedImage.image().getWidth();
            float var12 = textureAtlasSprite.getV0() * borrowedImage.image().getHeight();
            float var13 = (textureAtlasSprite.getU1() - textureAtlasSprite.getU0()) * borrowedImage.image().getWidth();
            float var14 = (textureAtlasSprite.getV1() - textureAtlasSprite.getV0()) * borrowedImage.image().getHeight();
            BLOCK_PAINT.setAlpha(var6);
            canvas.drawImageRect(
               borrowedImage.image(), Rect.makeXYWH(var11, var12, var13, var14), Rect.makeXYWH(var3, var4, var5, var5), SamplingMode.DEFAULT, BLOCK_PAINT, true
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
