package Evelyn.visual.ui.hud;

import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.event.events.VanillaHudRenderEvent;
import Evelyn.visual.i18n.LocalizedText;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.FontSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.CategoryGlyphs;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Path;
import io.github.humbleui.skija.PathBuilder;
import io.github.humbleui.types.RRect;
import java.awt.Color;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ModuleListHUD extends EpsilonHudModule {
   private static final int GRAY = -5592406;
   public static final ModuleListHUD INSTANCE = new ModuleListHUD();
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.6,
         0.05
      )
   );
   public final FontSetting font = this.add(new FontSetting("Font", "Client", ModuleListHUD::fontChoices));
   public final EnumSetting<ModuleListHUD.ColorMode> colorMode = this.add(new EnumSetting<>("Color Mode", ModuleListHUD.ColorMode.Sync));
   public final ColorSetting gradientStart = this.add(
      new ColorSetting("Start Color", new Color(114, 189, 244), false).visibleWhen(() -> this.colorMode.is(ModuleListHUD.ColorMode.Gradient))
   );
   public final ColorSetting gradientEnd = this.add(
      new ColorSetting("End Color", new Color(238, 132, 176), false).visibleWhen(() -> this.colorMode.is(ModuleListHUD.ColorMode.Gradient))
   );
   public final ColorSetting customColor = this.add(
      new ColorSetting("Custom Color", new Color(120, 198, 255), false).visibleWhen(() -> this.colorMode.is(ModuleListHUD.ColorMode.Custom))
   );
   public final BooleanSetting onlyImportant = this.add(new BooleanSetting("Only Important", false));
   public final BooleanSetting moduleInfo = this.add(new BooleanSetting("Module Info", true));
   public final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", false));
   public final BooleanSetting glow = this.add(new BooleanSetting("Glow", false));
   public final IntSetting glowStrength = this.add(new IntSetting("Glow Strength", 8, 1, 10, 1).visibleWhen(this.glow::get));
   public final BooleanSetting background = this.add(new BooleanSetting("Background", false));
   public final ColorSetting backgroundColor = this.add(new ColorSetting("Background Color", new Color(5, 9, 14, 128), true).visibleWhen(this.background::get));
   public final IntSetting backgroundRadius = this.add(new IntSetting("Background Radius", 3, 0, 8, 1).visibleWhen(this.background::get));
   public final BooleanSetting backgroundShadow = this.add(new BooleanSetting("Background Shadow", false).visibleWhen(this.background::get));
   public final BooleanSetting ico = this.add(new BooleanSetting("Ico", false).visibleWhen(this.background::get));
   public final BooleanSetting iconContinuous = this.add(
      new BooleanSetting("Icon Continuous", false).visibleWhen(() -> this.background.get() && this.ico.get())
   );
   public final BooleanSetting continuous = this.add(new BooleanSetting("Continuous", false).visibleWhen(this.background::get));
   public final BooleanSetting bar = this.add(new BooleanSetting("Bar", false).visibleWhen(this.background::get));
   public final IntSetting spacing = this.add(new IntSetting("Spacing", 0, -3, 3, 1));
   private final Map<Module, Float> visibility = new IdentityHashMap<>();

   private ModuleListHUD() {
      super("Array List", 1000, 16, 132.0F, 82.0F);
      this.setEnabled(true);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      if (!this.noPlayer() && !this.isMinecraftFont()) {
         float scaleValue = this.scale.get().floatValue();
         float var3 = 10.0F * scaleValue;
         float var4 = var3 * 1.35F;
         float var5 = 3.0F * scaleValue;
         float var6 = 2.0F * scaleValue;
         float var7 = 4.0F * scaleValue;
         float var8 = iconDiameter(var4, scaleValue);
         float var9 = this.iconGap(scaleValue);
         float var10 = this.iconsEnabled() ? var8 + var9 : 0.0F;
         List<ModuleListHUD.Row> list = this.collectRows();
         if (list.isEmpty()) {
            this.updateBounds(this.defaultWidth(), this.defaultHeight());
         } else {
            float var12 = 0.0F;

            for (ModuleListHUD.Row row : list) {
               if (row.alpha() > 0.01F) {
                  var12 = Math.max(var12, this.skijaWidth(row, var3));
               }
            }

            float var32 = var12 + (this.background.get() ? var5 * 2.0F + var6 : var7) + var10;
            float var33 = this.renderX(event, var32);
            float var15 = this.renderY(event, this.estimatedHeight(list, var4, scaleValue));
            boolean var16 = this.xPosition.get() > 500;
            Canvas canvas2 = event.canvas();
            float var18 = var15;
            int var19 = 0;
            ArrayList list2 = new ArrayList();

            for (ModuleListHUD.Row row2 : list) {
               float var23 = row2.alpha();
               if (!(var23 <= 0.01F)) {
                  float var24 = this.clientTextWidth(row2.name(), var3);
                  float var25 = var24 + (row2.suffix().isBlank() ? 0.0F : this.clientTextWidth(row2.suffix(), var3));
                  float var26 = (1.0F - var23) * (var32 + 10.0F * scaleValue);
                  float var28 = 0.0F;
                  float var29 = 0.0F;
                  float var30 = 0.0F;
                  float var27;
                  if (this.background.get()) {
                     var29 = var25 + var5 * 2.0F + var6;
                     var28 = var16 ? var33 + var32 - var10 - var29 + var26 : var33 - var26;
                     var27 = var28 + var5 + (var16 ? 0.0F : var6);
                     var30 = var28 + var29 + var9;
                  } else {
                     float var31 = var16 ? var33 + var32 - var25 + var26 : var33 - var26;
                     var27 = var16 ? var31 - 2.0F * scaleValue : var31 + 2.0F * scaleValue;
                  }

                  list2.add(new ModuleListHUD.RowLayout(row2, var27, var18, var25, var24, var19++, var28, var29, var30, var8));
                  var18 += (var4 + this.spacing.get().intValue() * scaleValue) * var23;
               }
            }

            if (this.background.get()) {
               this.drawBackground(canvas2, list2, var4, scaleValue, var16, withAlpha(this.backgroundColor.argb(), maxAlpha(list2)), false);
               if (this.bar.get()) {
                  this.drawBar(canvas2, list2, var4, scaleValue, var16, var16 ? var33 + var32 : var33, list.size(), false);
               }
            }

            if (this.iconsEnabled()) {
               this.drawCategoryIcons(canvas2, list2, var4, list.size(), false);
            }

            float var34 = Math.max(var4, var18 - var15);
            if (this.glow.get()) {
               SkijaUi.glowLayer(
                  canvas2,
                  var33,
                  var15,
                  var32,
                  var34,
                  4.0F * scaleValue,
                  this.glowStrength.get(),
                  () -> this.drawClientRows(canvas2, list2, list.size(), var4, var3, false)
               );
            }

            this.drawClientRows(canvas2, list2, list.size(), var4, var3, true);
            this.updateBounds(var32, var34);
         }
      }
   }

   @Listen
   private void onVanillaHud(VanillaHudRenderEvent vanillaHudRenderEvent) {
      if (!this.noPlayer() && this.isMinecraftFont()) {
         float scaleValue = this.scale.get().floatValue();
         byte var3 = 9;
         float var4 = var3 + this.spacing.get();
         float var5 = 3.0F;
         float var6 = 2.0F;
         float var7 = 4.0F;
         float var8 = iconDiameter(var4, 1.0F);
         float var9 = this.iconGap(1.0F);
         float var10 = this.iconsEnabled() ? var8 + var9 : 0.0F;
         List<ModuleListHUD.Row> list2 = this.collectRows();
         if (list2.isEmpty()) {
            this.updateBounds(this.defaultWidth(), this.defaultHeight());
         } else {
            float var12 = 0.0F;

            for (ModuleListHUD.Row row2 : list2) {
               if (row2.alpha() > 0.01F) {
                  var12 = Math.max(var12, this.vanillaWidth(row2));
               }
            }

            float var34 = var12 + (this.background.get() ? var5 * 2.0F + var6 : var7) + var10;
            float var35 = this.estimatedHeight(list2, var4, 1.0F);
            float var15 = var34 * scaleValue;
            float var16 = var35 * scaleValue;
            float var17 = this.renderX(vanillaHudRenderEvent.width(), var15);
            float var18 = this.renderY(vanillaHudRenderEvent.height(), var16);
            boolean var19 = this.xPosition.get() > 500;
            this.updateBounds(var15, Math.max(var4 * scaleValue, var16));
            float var20 = 0.0F;
            int var21 = 0;
            ArrayList<ModuleListHUD.RowLayout> list = new ArrayList<>();

            for (ModuleListHUD.Row row3 : list2) {
               float var25 = row3.alpha();
               if (!(var25 <= 0.01F)) {
                  int var26 = this.mc.font.width(row3.name());
                  float var27 = var26 + (row3.suffix().isBlank() ? 0 : this.mc.font.width(row3.suffix()));
                  float var28 = (1.0F - var25) * (var34 + 10.0F);
                  float var30 = 0.0F;
                  float var31 = 0.0F;
                  float var32 = 0.0F;
                  float var29;
                  if (this.background.get()) {
                     var31 = var27 + var5 * 2.0F + var6;
                     var30 = var19 ? var34 - var10 - var31 + var28 : -var28;
                     var29 = var30 + var5 + (var19 ? 0.0F : var6);
                     var32 = var30 + var31 + var9;
                  } else {
                     float var33 = var19 ? var34 - var27 + var28 : -var28;
                     var29 = var19 ? var33 - 2.0F : var33 + 2.0F;
                  }

                  list.add(new ModuleListHUD.RowLayout(row3, var29, var20, var27, var26, var21++, var30, var31, var32, var8));
                  var20 += (var4 + this.spacing.get().intValue()) * var25;
               }
            }

            if (this.background.get()) {
               int var36 = this.applyOpacity(withAlpha(this.backgroundColor.argb(), maxAlpha(list)));
               SkijaRenderer.renderMainTarget(var10x -> {
                  int var11x = var10x.save();

                  try {
                     var10x.translate(var17, var18);
                     var10x.scale(scaleValue, scaleValue);
                     this.drawBackground(var10x, list, var4, 1.0F, var19, var36, true);
                     if (this.bar.get()) {
                        this.drawBar(var10x, list, var4, 1.0F, var19, var19 ? var34 : 0.0F, list2.size(), true);
                     }

                     if (this.iconsEnabled()) {
                        this.drawCategoryIcons(var10x, list, var4, list2.size(), true);
                     }
                  } finally {
                     var10x.restoreToCount(var11x);
                  }
               });
            }

            GuiGraphicsExtractor graphics2 = vanillaHudRenderEvent.graphics();
            graphics2.pose().pushMatrix();
            graphics2.pose().translate(var17, var18);
            graphics2.pose().scale(scaleValue, scaleValue);

            for (ModuleListHUD.RowLayout rowLayout : list) {
               ModuleListHUD.Row row4 = rowLayout.row();
               int count = this.applyOpacity(withAlpha(this.rowColor(rowLayout.index(), list2.size()), row4.alpha()));
               this.drawVanillaText(graphics2, row4.name(), rowLayout.textX(), rowLayout.y(), count);
               if (!row4.suffix().isBlank()) {
                  this.drawVanillaText(
                     graphics2, row4.suffix(), rowLayout.textX() + rowLayout.nameWidth(), rowLayout.y(), this.applyOpacity(withAlpha(-5592406, row4.alpha()))
                  );
               }
            }

            graphics2.pose().popMatrix();
         }
      }
   }

   private void drawBackground(Canvas canvas, List<ModuleListHUD.RowLayout> list, float var3, float var4, boolean var5, int var6, boolean var7) {
      if (!list.isEmpty() && (var6 >>> 24 & 0xFF) != 0) {
         float var8 = this.continuous.get() ? 1.25F * var4 : -0.65F * var4;
         float backgroundRadiusValue = this.backgroundRadius.get().intValue() * var4;
         PathBuilder pathBuilder = new PathBuilder();

         try {
            for (int index = 0; index < list.size(); index++) {
               ModuleListHUD.RowLayout rowLayout = (ModuleListHUD.RowLayout)list.get(index);
               float var13 = rowLayout.backgroundX();
               float var14 = rowLayout.backgroundWidth();
               float var15 = rowLayout.y() - var8;
               float var16 = rowLayout.y() + var3 + var8;
               if (this.continuous.get() && index + 1 < list.size()) {
                  var16 = Math.max(var16, ((ModuleListHUD.RowLayout)list.get(index + 1)).y() + var8);
               }

               float var17 = Math.max(1.0F, var16 - var15);
               boolean var18 = this.iconsEnabled() && this.iconContinuous.get();
               float var19 = var14 + (var18 ? rowLayout.iconDiameter() : 0.0F);
               float var20 = Math.min(backgroundRadiusValue, Math.min(var19, var17) * 0.5F);
               float var21 = Math.min(var17 * 0.5F, Math.max(var20, rowLayout.iconDiameter() * 0.5F));
               float[] array = var18
                  ? new float[]{var20, var20, var21, var21, var21, var21, var20, var20}
                  : (
                     this.iconsEnabled()
                        ? new float[]{var20, var20, var20, var20, var20, var20, var20, var20}
                        : (
                           var5
                              ? new float[]{var20, var20, 0.0F, 0.0F, 0.0F, 0.0F, var20, var20}
                              : new float[]{0.0F, 0.0F, var20, var20, var20, var20, 0.0F, 0.0F}
                        )
                  );
               pathBuilder.addRRect(RRect.makeComplexXYWH(var13, var15, var19, var17, array));
               if (this.iconsEnabled() && !var18) {
                  float var23 = iconY(rowLayout, var3);
                  float var24 = rowLayout.iconDiameter();
                  pathBuilder.addRRect(RRect.makeXYWH(rowLayout.iconX(), var23, var24, var24, var24 * 0.5F));
               }
            }

            Path path = pathBuilder.detach();

            try {
               if (this.backgroundShadow.get()) {
                  int var30 = withAlpha(-1946157056, maxAlpha(list));
                  if (var7) {
                     var30 = this.applyOpacity(var30);
                  }

                  SkijaUi.dropShadowPath(canvas, path, 7.0F * var4, var30);
               }

               if (MenuThemes.isPrism()) {
                  HudRenderUtil.coloredPath(canvas, path, var6);
               } else {
                  SkijaUi.fillPath(canvas, path, var6);
               }
            } catch (Throwable error4) {
               if (path != null) {
                  try {
                     path.close();
                  } catch (Throwable error3) {
                     error4.addSuppressed(error3);
                  }
               }

               throw error4;
            }

            if (path != null) {
               path.close();
            }
         } catch (Throwable error) {
            try {
               pathBuilder.close();
            } catch (Throwable error2) {
               error.addSuppressed(error2);
            }

            throw error;
         }

         pathBuilder.close();
      }
   }

   private void drawCategoryIcons(Canvas canvas, List<ModuleListHUD.RowLayout> list, float var3, int var4, boolean var5) {
      for (ModuleListHUD.RowLayout rowLayout : list) {
         float var8 = rowLayout.iconDiameter() * 0.64F;
         String text = categoryIcon(rowLayout.row().category());
         float var10 = SkijaUi.iconWidth(text, var8, SkijaUi.IconSet.LUCIDE);
         int var11 = withAlpha(this.rowColor(rowLayout.index(), var4), rowLayout.row().alpha());
         if (var5) {
            var11 = this.applyOpacity(var11);
         }

         SkijaUi.icon(
            canvas,
            text,
            rowLayout.iconX() + (rowLayout.iconDiameter() - var10) * 0.5F,
            iconY(rowLayout, var3),
            rowLayout.iconDiameter(),
            var11,
            var8,
            SkijaUi.IconSet.LUCIDE
         );
      }
   }

   private boolean iconsEnabled() {
      return this.background.get() && this.ico.get();
   }

   private float iconGap(float var1) {
      return this.iconContinuous.get() ? 0.0F : 2.5F * var1;
   }

   private static float iconDiameter(float var0, float var1) {
      return Math.max(6.0F * var1, var0 - 2.0F * var1);
   }

   private static float iconY(ModuleListHUD.RowLayout rowLayout, float var1) {
      return rowLayout.y() + (var1 - rowLayout.iconDiameter()) * 0.5F;
   }

   private static String categoryIcon(Category category2) {
      return CategoryGlyphs.forCategory(category2);
   }

   private void drawBar(Canvas canvas, List<ModuleListHUD.RowLayout> list, float var3, float var4, boolean var5, float var6, int var7, boolean var8) {
      if (!list.isEmpty()) {
         float var9 = 1.25F * var4;
         float var10 = Math.max(1.0F, 1.5F * var4);
         float var11 = var5 ? var6 - var10 : var6;

         for (int index2 = 0; index2 < list.size(); index2++) {
            ModuleListHUD.RowLayout rowLayout = (ModuleListHUD.RowLayout)list.get(index2);
            float var14 = rowLayout.y() - var9;
            float var15 = rowLayout.y() + var3 + var9;
            if (index2 + 1 < list.size()) {
               var15 = Math.max(var15, ((ModuleListHUD.RowLayout)list.get(index2 + 1)).y() + var9);
            }

            int var16 = withAlpha(this.rowColor(rowLayout.index(), var7), rowLayout.row().alpha());
            if (var8) {
               var16 = this.applyOpacity(var16);
            }

            SkijaUi.fill(canvas, var11, var14, var10, Math.max(1.0F, var15 - var14), var16);
         }
      }
   }

   private static float maxAlpha(List<ModuleListHUD.RowLayout> list) {
      float var1 = 0.0F;

      for (ModuleListHUD.RowLayout rowLayout : list) {
         var1 = Math.max(var1, rowLayout.row().alpha());
      }

      return var1;
   }

   private void drawClientText(Canvas canvas, String text, float var3, float var4, float var5, int var6, float var7) {
      if (this.shadow.get()) {
         SkijaUi.textShadowWithFallback(canvas, text, var3, var4, var5, var6, var7, this.clientFontOverride());
      } else {
         SkijaUi.textWithFallback(canvas, text, var3, var4, var5, var6, var7, this.clientFontOverride());
      }
   }

   private void drawClientRows(Canvas canvas, List<ModuleListHUD.RowLayout> list, int var3, float var4, float var5, boolean var6) {
      for (ModuleListHUD.RowLayout rowLayout : list) {
         ModuleListHUD.Row row2 = rowLayout.row();
         int var10 = withAlpha(this.rowColor(rowLayout.index(), var3), row2.alpha());
         if (var6) {
            this.drawClientText(canvas, row2.name(), rowLayout.textX(), rowLayout.y(), var4, var10, var5);
         } else {
            SkijaUi.textWithFallback(canvas, row2.name(), rowLayout.textX(), rowLayout.y(), var4, var10, var5, this.clientFontOverride());
         }

         if (!row2.suffix().isBlank()) {
            int var11 = withAlpha(-5592406, row2.alpha());
            if (var6) {
               this.drawClientText(canvas, row2.suffix(), rowLayout.textX() + rowLayout.nameWidth(), rowLayout.y(), var4, var11, var5);
            } else {
               SkijaUi.textWithFallback(canvas, row2.suffix(), rowLayout.textX() + rowLayout.nameWidth(), rowLayout.y(), var4, var11, var5, this.clientFontOverride());
            }
         }
      }
   }

   private void drawVanillaText(GuiGraphicsExtractor graphics, String text2, float var3, float var4, int var5) {
      int var6 = Math.round(var3);
      int var7 = Math.round(var4);
      if (this.glow.get()) {
         int var8 = 48 + Math.max(1, Math.min(10, this.glowStrength.get())) * 20;
         int var9 = Math.min(var8, var5 >>> 24 & 0xFF);
         int var10 = var9 << 24 | var5 & 16777215;
         graphics.text(this.mc.font, text2, var6 - 1, var7, var10, false);
         graphics.text(this.mc.font, text2, var6 + 1, var7, var10, false);
         graphics.text(this.mc.font, text2, var6, var7 - 1, var10, false);
         graphics.text(this.mc.font, text2, var6, var7 + 1, var10, false);
         graphics.text(this.mc.font, text2, var6 - 1, var7 - 1, var10, false);
         graphics.text(this.mc.font, text2, var6 + 1, var7 - 1, var10, false);
         graphics.text(this.mc.font, text2, var6 - 1, var7 + 1, var10, false);
         graphics.text(this.mc.font, text2, var6 + 1, var7 + 1, var10, false);
      }

      graphics.text(this.mc.font, text2, var6, var7, var5, this.shadow.get());
   }

   @Override
   protected boolean usesSharedOpacityLayer() {
      return !this.isMinecraftFont();
   }

   private List<ModuleListHUD.Row> collectRows() {
      ArrayList list = new ArrayList();

      for (Module module : ModuleManager.INSTANCE.modules()) {
         if (module != this
            && module != HUD.INSTANCE
            && !module.isHidden()
            && !(module instanceof EpsilonHudModule)
            && module.category() != Category.HUD
            && module.isToggleable()
            && (!this.onlyImportant.get() || module.category() != Category.RENDER)) {
            float var4 = module.isEnabled() ? 1.0F : 0.0F;
            float var5 = this.visibility.getOrDefault(module, var4);
            var5 += (var4 - var5) * 0.16F;
            if (Math.abs(var4 - var5) < 0.004F) {
               var5 = var4;
            }

            this.visibility.put(module, var5);
            if (!(var5 <= 0.01F)) {
               String text = splitName(module.displayName());
               String text2 = this.moduleInfo.get() && module.getInfo() != null ? " " + LocalizedText.freeform(module.getInfo().trim()) : "";
               list.add(new ModuleListHUD.Row(text, text2, module.category(), var5));
            }
         }
      }

      this.sortRowsByWidth(list);
      return list;
   }

   private int rowColor(int var1, int var2) {
      return switch ((ModuleListHUD.ColorMode)this.colorMode.get()) {
         case Sync -> HUD.INSTANCE.whiteMode.get() ? -1 : HUD.INSTANCE.getColor(var1);
         case Gradient -> this.gradient(var1, var2);
         case Rainbow -> rainbow(var1);
         case Custom -> this.customColor.argb();
      };
   }

   private int gradient(int var1, int var2) {
      float var3 = var2 <= 1 ? 0.0F : (float)var1 / (var2 - 1);
      Color color2 = this.gradientStart.get();
      Color color = this.gradientEnd.get();
      int var6 = Math.round(color2.getRed() + (color.getRed() - color2.getRed()) * var3);
      int var7 = Math.round(color2.getGreen() + (color.getGreen() - color2.getGreen()) * var3);
      int var8 = Math.round(color2.getBlue() + (color.getBlue() - color2.getBlue()) * var3);
      return 0xFF000000 | var6 << 16 | var7 << 8 | var8;
   }

   private static int rainbow(int var0) {
      double var1 = Math.ceil(System.currentTimeMillis() - var0 * 110L)
         / 11.0
         % 360.0;
      int var3 = Color.HSBtoRGB(
         (float)(var1 / 360.0), 1.0F, 1.0F
      );
      return 0xFF000000 | var3 & 16777215;
   }

   private float estimatedHeight(List<ModuleListHUD.Row> list, float var2, float var3) {
      float var4 = 0.0F;

      for (ModuleListHUD.Row row : list) {
         if (row.alpha() > 0.01F) {
            var4 += (var2 + this.spacing.get().intValue() * var3) * row.alpha();
         }
      }

      return Math.max(var2, var4);
   }

   private float skijaWidth(ModuleListHUD.Row row, float var2) {
      float var3 = this.clientTextWidth(row.name(), var2);
      return row.suffix().isBlank() ? var3 : var3 + this.clientTextWidth(row.suffix(), var2);
   }

   private void sortRowsByWidth(List<ModuleListHUD.Row> list) {
      float[] array = new float[list.size()];

      for (int index3 = 0; index3 < list.size(); index3++) {
         array[index3] = this.rowSortWidth((ModuleListHUD.Row)list.get(index3));
      }

      for (int index = list.size() - 1; index > 0; index--) {
         boolean var4 = false;

         for (int index2 = 0; index2 < index; index2++) {
            if (array[index2] < array[index2 + 1]) {
               ModuleListHUD.Row row = (ModuleListHUD.Row)list.get(index2);
               list.set(index2, (ModuleListHUD.Row)list.get(index2 + 1));
               list.set(index2 + 1, row);
               float var7 = array[index2];
               array[index2] = array[index2 + 1];
               array[index2 + 1] = var7;
               var4 = true;
            }
         }

         if (!var4) {
            return;
         }
      }
   }

   private float rowSortWidth(ModuleListHUD.Row row) {
      return this.isMinecraftFont() ? this.vanillaWidth(row) : this.skijaWidth(row, 10.0F);
   }

   private boolean isMinecraftFont() {
      return "Minecraft".equalsIgnoreCase(this.font.get());
   }

   private String clientFontOverride() {
      return "Client".equalsIgnoreCase(this.font.get()) ? null : this.font.get();
   }

   private float clientTextWidth(String text, float var2) {
      return SkijaUi.textWidthWithFallback(text, var2, this.clientFontOverride());
   }

   private static List<String> fontChoices() {
      ArrayList list = new ArrayList<>(SkijaUi.availableFontNames());
      list.add(1, "Minecraft");
      return list;
   }

   private float vanillaWidth(ModuleListHUD.Row row) {
      int var2 = this.mc.font.width(row.name());
      return row.suffix().isBlank() ? var2 : var2 + this.mc.font.width(row.suffix());
   }

   private static String splitName(String text) {
      return text.replaceAll("(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", " ");
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Math.max(0, Math.min(255, Math.round((var0 >>> 24 & 0xFF) * var1)));
      return var2 << 24 | var0 & 16777215;
   }

   @Override
   public int editorColor() {
      return this.rowColor(0, 2);
   }

   public enum ColorMode {
      Sync,
      Gradient,
      Rainbow,
      Custom;
   }

   private record Row(String name, String suffix, Category category, float alpha) {
   }

   private record RowLayout(
      ModuleListHUD.Row row,
      float textX,
      float y,
      float rowWidth,
      float nameWidth,
      int index,
      float backgroundX,
      float backgroundWidth,
      float iconX,
      float iconDiameter
   ) {
   }
}
