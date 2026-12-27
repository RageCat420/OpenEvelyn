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
         float fontSize = 10.0F * scaleValue;
         float rowHeight = fontSize * 1.35F;
         float sidePadding = 3.0F * scaleValue;
         float outerPadding = 2.0F * scaleValue;
         float plainPadding = 4.0F * scaleValue;
         float iconDiameter2 = iconDiameter(rowHeight, scaleValue);
         float iconSpacing = this.iconGap(scaleValue);
         float iconAreaWidth = this.iconsEnabled() ? iconDiameter2 + iconSpacing : 0.0F;
         List<ModuleListHUD.Row> list = this.collectRows();
         if (list.isEmpty()) {
            this.updateBounds(this.defaultWidth(), this.defaultHeight());
         } else {
            float maxRowWidth = 0.0F;

            for (ModuleListHUD.Row row : list) {
               if (row.alpha() > 0.01F) {
                  maxRowWidth = Math.max(maxRowWidth, this.skijaWidth(row, fontSize));
               }
            }

            float panelWidth = maxRowWidth + (this.background.get() ? sidePadding * 2.0F + outerPadding : plainPadding) + iconAreaWidth;
            float panelX = this.renderX(event, panelWidth);
            float panelY = this.renderY(event, this.estimatedHeight(list, rowHeight, scaleValue));
            boolean rightAligned = this.xPosition.get() > 500;
            Canvas canvas2 = event.canvas();
            float rowY = panelY;
            int rowIndex = 0;
            ArrayList list2 = new ArrayList();

            for (ModuleListHUD.Row row2 : list) {
               float alpha2 = row2.alpha();
               if (!(alpha2 <= 0.01F)) {
                  float nameWidth = this.clientTextWidth(row2.name(), fontSize);
                  float rowWidth = nameWidth + (row2.suffix().isBlank() ? 0.0F : this.clientTextWidth(row2.suffix(), fontSize));
                  float slideOffset = (1.0F - alpha2) * (panelWidth + 10.0F * scaleValue);
                  float backgroundX = 0.0F;
                  float backgroundWidth = 0.0F;
                  float iconX = 0.0F;
                  float textX;
                  if (this.background.get()) {
                     backgroundWidth = rowWidth + sidePadding * 2.0F + outerPadding;
                     backgroundX = rightAligned ? panelX + panelWidth - iconAreaWidth - backgroundWidth + slideOffset : panelX - slideOffset;
                     textX = backgroundX + sidePadding + (rightAligned ? 0.0F : outerPadding);
                     iconX = backgroundX + backgroundWidth + iconSpacing;
                  } else {
                     float baseTextX = rightAligned ? panelX + panelWidth - rowWidth + slideOffset : panelX - slideOffset;
                     textX = rightAligned ? baseTextX - 2.0F * scaleValue : baseTextX + 2.0F * scaleValue;
                  }

                  list2.add(new ModuleListHUD.RowLayout(row2, textX, rowY, rowWidth, nameWidth, rowIndex++, backgroundX, backgroundWidth, iconX, iconDiameter2));
                  rowY += (rowHeight + this.spacing.get().intValue() * scaleValue) * alpha2;
               }
            }

            if (this.background.get()) {
               this.drawBackground(canvas2, list2, rowHeight, scaleValue, rightAligned, withAlpha(this.backgroundColor.argb(), maxAlpha(list2)), false);
               if (this.bar.get()) {
                  this.drawBar(canvas2, list2, rowHeight, scaleValue, rightAligned, rightAligned ? panelX + panelWidth : panelX, list.size(), false);
               }
            }

            if (this.iconsEnabled()) {
               this.drawCategoryIcons(canvas2, list2, rowHeight, list.size(), false);
            }

            float totalHeight = Math.max(rowHeight, rowY - panelY);
            if (this.glow.get()) {
               SkijaUi.glowLayer(
                  canvas2,
                  panelX,
                  panelY,
                  panelWidth,
                  totalHeight,
                  4.0F * scaleValue,
                  this.glowStrength.get(),
                  () -> this.drawClientRows(canvas2, list2, list.size(), rowHeight, fontSize, false)
               );
            }

            this.drawClientRows(canvas2, list2, list.size(), rowHeight, fontSize, true);
            this.updateBounds(panelWidth, totalHeight);
         }
      }
   }

   @Listen
   private void onVanillaHud(VanillaHudRenderEvent vanillaHudRenderEvent) {
      if (!this.noPlayer() && this.isMinecraftFont()) {
         float scaleValue = this.scale.get().floatValue();
         byte rowHeight = 9;
         float rowStep = rowHeight + this.spacing.get();
         float sidePadding = 3.0F;
         float outerPadding = 2.0F;
         float plainPadding = 4.0F;
         float iconDiameter2 = iconDiameter(rowStep, 1.0F);
         float iconSpacing = this.iconGap(1.0F);
         float iconAreaWidth = this.iconsEnabled() ? iconDiameter2 + iconSpacing : 0.0F;
         List<ModuleListHUD.Row> list2 = this.collectRows();
         if (list2.isEmpty()) {
            this.updateBounds(this.defaultWidth(), this.defaultHeight());
         } else {
            float maxRowWidth = 0.0F;

            for (ModuleListHUD.Row row2 : list2) {
               if (row2.alpha() > 0.01F) {
                  maxRowWidth = Math.max(maxRowWidth, this.vanillaWidth(row2));
               }
            }

            float panelWidth = maxRowWidth + (this.background.get() ? sidePadding * 2.0F + outerPadding : plainPadding) + iconAreaWidth;
            float panelHeight = this.estimatedHeight(list2, rowStep, 1.0F);
            float scaledWidth = panelWidth * scaleValue;
            float scaledHeight = panelHeight * scaleValue;
            float panelX = this.renderX(vanillaHudRenderEvent.width(), scaledWidth);
            float panelY = this.renderY(vanillaHudRenderEvent.height(), scaledHeight);
            boolean rightAligned = this.xPosition.get() > 500;
            this.updateBounds(scaledWidth, Math.max(rowStep * scaleValue, scaledHeight));
            float rowY = 0.0F;
            int rowIndex = 0;
            ArrayList<ModuleListHUD.RowLayout> list = new ArrayList<>();

            for (ModuleListHUD.Row row3 : list2) {
               float alpha2 = row3.alpha();
               if (!(alpha2 <= 0.01F)) {
                  int nameTextWidth = this.mc.font.width(row3.name());
                  float rowWidth = nameTextWidth + (row3.suffix().isBlank() ? 0 : this.mc.font.width(row3.suffix()));
                  float slideOffset = (1.0F - alpha2) * (panelWidth + 10.0F);
                  float backgroundX = 0.0F;
                  float backgroundWidth = 0.0F;
                  float iconX = 0.0F;
                  float rowTextX;
                  if (this.background.get()) {
                     backgroundWidth = rowWidth + sidePadding * 2.0F + outerPadding;
                     backgroundX = rightAligned ? panelWidth - iconAreaWidth - backgroundWidth + slideOffset : -slideOffset;
                     rowTextX = backgroundX + sidePadding + (rightAligned ? 0.0F : outerPadding);
                     iconX = backgroundX + backgroundWidth + iconSpacing;
                  } else {
                     float baseTextX = rightAligned ? panelWidth - rowWidth + slideOffset : -slideOffset;
                     rowTextX = rightAligned ? baseTextX - 2.0F : baseTextX + 2.0F;
                  }

                  list.add(new ModuleListHUD.RowLayout(row3, rowTextX, rowY, rowWidth, nameTextWidth, rowIndex++, backgroundX, backgroundWidth, iconX, iconDiameter2));
                  rowY += (rowStep + this.spacing.get().intValue()) * alpha2;
               }
            }

            if (this.background.get()) {
               int backgroundFillColor = this.applyOpacity(withAlpha(this.backgroundColor.argb(), maxAlpha(list)));
               SkijaRenderer.renderMainTarget(canvas -> {
                  int saveCount = canvas.save();

                  try {
                     canvas.translate(panelX, panelY);
                     canvas.scale(scaleValue, scaleValue);
                     this.drawBackground(canvas, list, rowStep, 1.0F, rightAligned, backgroundFillColor, true);
                     if (this.bar.get()) {
                        this.drawBar(canvas, list, rowStep, 1.0F, rightAligned, rightAligned ? panelWidth : 0.0F, list2.size(), true);
                     }

                     if (this.iconsEnabled()) {
                        this.drawCategoryIcons(canvas, list, rowStep, list2.size(), true);
                     }
                  } finally {
                     canvas.restoreToCount(saveCount);
                  }
               });
            }

            GuiGraphicsExtractor graphics2 = vanillaHudRenderEvent.graphics();
            graphics2.pose().pushMatrix();
            graphics2.pose().translate(panelX, panelY);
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

   private void drawBackground(Canvas canvas, List<ModuleListHUD.RowLayout> list, float rowHeight, float scale, boolean rightAligned, int color, boolean opacityApplied) {
      if (!list.isEmpty() && (color >>> 24 & 0xFF) != 0) {
         float continuous2 = this.continuous.get() ? 1.25F * scale : -0.65F * scale;
         float backgroundRadiusValue = this.backgroundRadius.get().intValue() * scale;
         PathBuilder pathBuilder = new PathBuilder();

         try {
            for (int index = 0; index < list.size(); index++) {
               ModuleListHUD.RowLayout rowLayout = (ModuleListHUD.RowLayout)list.get(index);
               float backgroundX2 = rowLayout.backgroundX();
               float backgroundWidth2 = rowLayout.backgroundWidth();
               float rowTop = rowLayout.y() - continuous2;
               float rowBottom = rowLayout.y() + rowHeight + continuous2;
               if (this.continuous.get() && index + 1 < list.size()) {
                  rowBottom = Math.max(rowBottom, ((ModuleListHUD.RowLayout)list.get(index + 1)).y() + continuous2);
               }

               float shapeHeight = Math.max(1.0F, rowBottom - rowTop);
               boolean continuousIcons = this.iconsEnabled() && this.iconContinuous.get();
               float rowBackgroundWidth = backgroundWidth2 + (continuousIcons ? rowLayout.iconDiameter() : 0.0F);
               float leftRadius = Math.min(backgroundRadiusValue, Math.min(rowBackgroundWidth, shapeHeight) * 0.5F);
               float rightRadius = Math.min(shapeHeight * 0.5F, Math.max(leftRadius, rowLayout.iconDiameter() * 0.5F));
               float[] array = continuousIcons
                  ? new float[]{leftRadius, leftRadius, rightRadius, rightRadius, rightRadius, rightRadius, leftRadius, leftRadius}
                  : (
                     this.iconsEnabled()
                        ? new float[]{leftRadius, leftRadius, leftRadius, leftRadius, leftRadius, leftRadius, leftRadius, leftRadius}
                        : (
                           rightAligned
                              ? new float[]{leftRadius, leftRadius, 0.0F, 0.0F, 0.0F, 0.0F, leftRadius, leftRadius}
                              : new float[]{0.0F, 0.0F, leftRadius, leftRadius, leftRadius, leftRadius, 0.0F, 0.0F}
                        )
                  );
               pathBuilder.addRRect(RRect.makeComplexXYWH(backgroundX2, rowTop, rowBackgroundWidth, shapeHeight, array));
               if (this.iconsEnabled() && !continuousIcons) {
                  float iconY2 = iconY(rowLayout, rowHeight);
                  float iconDiameter2 = rowLayout.iconDiameter();
                  pathBuilder.addRRect(RRect.makeXYWH(rowLayout.iconX(), iconY2, iconDiameter2, iconDiameter2, iconDiameter2 * 0.5F));
               }
            }

            Path path = pathBuilder.detach();

            try {
               if (this.backgroundShadow.get()) {
                  int withAlpha2 = withAlpha(-1946157056, maxAlpha(list));
                  if (opacityApplied) {
                     withAlpha2 = this.applyOpacity(withAlpha2);
                  }

                  SkijaUi.dropShadowPath(canvas, path, 7.0F * scale, withAlpha2);
               }

               if (MenuThemes.isPrism()) {
                  HudRenderUtil.coloredPath(canvas, path, color);
               } else {
                  SkijaUi.fillPath(canvas, path, color);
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

   private void drawCategoryIcons(Canvas canvas, List<ModuleListHUD.RowLayout> list, float rowHeight, int rowCount, boolean opacityApplied) {
      for (ModuleListHUD.RowLayout rowLayout : list) {
         float iconSize = rowLayout.iconDiameter() * 0.64F;
         String text = categoryIcon(rowLayout.row().category());
         float glyphWidth = SkijaUi.iconWidth(text, iconSize, SkijaUi.IconSet.LUCIDE);
         int withAlpha2 = withAlpha(this.rowColor(rowLayout.index(), rowCount), rowLayout.row().alpha());
         if (opacityApplied) {
            withAlpha2 = this.applyOpacity(withAlpha2);
         }

         SkijaUi.icon(
            canvas,
            text,
            rowLayout.iconX() + (rowLayout.iconDiameter() - glyphWidth) * 0.5F,
            iconY(rowLayout, rowHeight),
            rowLayout.iconDiameter(),
            withAlpha2,
            iconSize,
            SkijaUi.IconSet.LUCIDE
         );
      }
   }

   private boolean iconsEnabled() {
      return this.background.get() && this.ico.get();
   }

   private float iconGap(float scale) {
      return this.iconContinuous.get() ? 0.0F : 2.5F * scale;
   }

   private static float iconDiameter(float rowHeight, float scale) {
      return Math.max(6.0F * scale, rowHeight - 2.0F * scale);
   }

   private static float iconY(ModuleListHUD.RowLayout rowLayout, float rowHeight) {
      return rowLayout.y() + (rowHeight - rowLayout.iconDiameter()) * 0.5F;
   }

   private static String categoryIcon(Category category2) {
      return CategoryGlyphs.forCategory(category2);
   }

   private void drawBar(Canvas canvas, List<ModuleListHUD.RowLayout> list, float rowHeight, float scale, boolean rightAligned, float barX, int rowCount, boolean opacityApplied) {
      if (!list.isEmpty()) {
         float barOverlap = 1.25F * scale;
         float barWidth = Math.max(1.0F, 1.5F * scale);
         float barLeftX = rightAligned ? barX - barWidth : barX;

         for (int index2 = 0; index2 < list.size(); index2++) {
            ModuleListHUD.RowLayout rowLayout = (ModuleListHUD.RowLayout)list.get(index2);
            float barTop = rowLayout.y() - barOverlap;
            float barBottom = rowLayout.y() + rowHeight + barOverlap;
            if (index2 + 1 < list.size()) {
               barBottom = Math.max(barBottom, ((ModuleListHUD.RowLayout)list.get(index2 + 1)).y() + barOverlap);
            }

            int withAlpha2 = withAlpha(this.rowColor(rowLayout.index(), rowCount), rowLayout.row().alpha());
            if (opacityApplied) {
               withAlpha2 = this.applyOpacity(withAlpha2);
            }

            SkijaUi.fill(canvas, barLeftX, barTop, barWidth, Math.max(1.0F, barBottom - barTop), withAlpha2);
         }
      }
   }

   private static float maxAlpha(List<ModuleListHUD.RowLayout> list) {
      float maxRowAlpha = 0.0F;

      for (ModuleListHUD.RowLayout rowLayout : list) {
         maxRowAlpha = Math.max(maxRowAlpha, rowLayout.row().alpha());
      }

      return maxRowAlpha;
   }

   private void drawClientText(Canvas canvas, String text, float x, float y, float height, int color, float fontSize) {
      if (this.shadow.get()) {
         SkijaUi.textShadowWithFallback(canvas, text, x, y, height, color, fontSize, this.clientFontOverride());
      } else {
         SkijaUi.textWithFallback(canvas, text, x, y, height, color, fontSize, this.clientFontOverride());
      }
   }

   private void drawClientRows(Canvas canvas, List<ModuleListHUD.RowLayout> list, int rowCount, float rowHeight, float fontSize, boolean useShadow) {
      for (ModuleListHUD.RowLayout rowLayout : list) {
         ModuleListHUD.Row row2 = rowLayout.row();
         int withAlpha2 = withAlpha(this.rowColor(rowLayout.index(), rowCount), row2.alpha());
         if (useShadow) {
            this.drawClientText(canvas, row2.name(), rowLayout.textX(), rowLayout.y(), rowHeight, withAlpha2, fontSize);
         } else {
            SkijaUi.textWithFallback(canvas, row2.name(), rowLayout.textX(), rowLayout.y(), rowHeight, withAlpha2, fontSize, this.clientFontOverride());
         }

         if (!row2.suffix().isBlank()) {
            int withAlpha3 = withAlpha(-5592406, row2.alpha());
            if (useShadow) {
               this.drawClientText(canvas, row2.suffix(), rowLayout.textX() + rowLayout.nameWidth(), rowLayout.y(), rowHeight, withAlpha3, fontSize);
            } else {
               SkijaUi.textWithFallback(canvas, row2.suffix(), rowLayout.textX() + rowLayout.nameWidth(), rowLayout.y(), rowHeight, withAlpha3, fontSize, this.clientFontOverride());
            }
         }
      }
   }

   private void drawVanillaText(GuiGraphicsExtractor graphics, String text2, float x, float y, int color) {
      int textX = Math.round(x);
      int textY = Math.round(y);
      if (this.glow.get()) {
         int glowAlphaCap = 48 + Math.max(1, Math.min(10, this.glowStrength.get())) * 20;
         int glowAlpha = Math.min(glowAlphaCap, color >>> 24 & 0xFF);
         int glowColor = glowAlpha << 24 | color & 16777215;
         graphics.text(this.mc.font, text2, textX - 1, textY, glowColor, false);
         graphics.text(this.mc.font, text2, textX + 1, textY, glowColor, false);
         graphics.text(this.mc.font, text2, textX, textY - 1, glowColor, false);
         graphics.text(this.mc.font, text2, textX, textY + 1, glowColor, false);
         graphics.text(this.mc.font, text2, textX - 1, textY - 1, glowColor, false);
         graphics.text(this.mc.font, text2, textX + 1, textY - 1, glowColor, false);
         graphics.text(this.mc.font, text2, textX - 1, textY + 1, glowColor, false);
         graphics.text(this.mc.font, text2, textX + 1, textY + 1, glowColor, false);
      }

      graphics.text(this.mc.font, text2, textX, textY, color, this.shadow.get());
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
            float targetVisibility = module.isEnabled() ? 1.0F : 0.0F;
            float visibility2 = this.visibility.getOrDefault(module, targetVisibility);
            visibility2 += (targetVisibility - visibility2) * 0.16F;
            if (Math.abs(targetVisibility - visibility2) < 0.004F) {
               visibility2 = targetVisibility;
            }

            this.visibility.put(module, visibility2);
            if (!(visibility2 <= 0.01F)) {
               String text = splitName(module.displayName());
               String text2 = this.moduleInfo.get() && module.getInfo() != null ? " " + LocalizedText.freeform(module.getInfo().trim()) : "";
               list.add(new ModuleListHUD.Row(text, text2, module.category(), visibility2));
            }
         }
      }

      this.sortRowsByWidth(list);
      return list;
   }

   private int rowColor(int rowIndex, int rowCount) {
      return switch ((ModuleListHUD.ColorMode)this.colorMode.get()) {
         case Sync -> HUD.INSTANCE.whiteMode.get() ? -1 : HUD.INSTANCE.getColor(rowIndex);
         case Gradient -> this.gradient(rowIndex, rowCount);
         case Rainbow -> rainbow(rowIndex);
         case Custom -> this.customColor.argb();
      };
   }

   private int gradient(int index, int count) {
      float progress = count <= 1 ? 0.0F : (float)index / (count - 1);
      Color color2 = this.gradientStart.get();
      Color color = this.gradientEnd.get();
      int red = Math.round(color2.getRed() + (color.getRed() - color2.getRed()) * progress);
      int green = Math.round(color2.getGreen() + (color.getGreen() - color2.getGreen()) * progress);
      int blue = Math.round(color2.getBlue() + (color.getBlue() - color2.getBlue()) * progress);
      return 0xFF000000 | red << 16 | green << 8 | blue;
   }

   private static int rainbow(int index) {
      double now = Math.ceil(System.currentTimeMillis() - index * 110L)
         / 11.0
         % 360.0;
      int rgb = Color.HSBtoRGB(
         (float)(now / 360.0), 1.0F, 1.0F
      );
      return 0xFF000000 | rgb & 16777215;
   }

   private float estimatedHeight(List<ModuleListHUD.Row> list, float rowStep, float scale) {
      float totalHeight = 0.0F;

      for (ModuleListHUD.Row row : list) {
         if (row.alpha() > 0.01F) {
            totalHeight += (rowStep + this.spacing.get().intValue() * scale) * row.alpha();
         }
      }

      return Math.max(rowStep, totalHeight);
   }

   private float skijaWidth(ModuleListHUD.Row row, float fontSize) {
      float nameWidth = this.clientTextWidth(row.name(), fontSize);
      return row.suffix().isBlank() ? nameWidth : nameWidth + this.clientTextWidth(row.suffix(), fontSize);
   }

   private void sortRowsByWidth(List<ModuleListHUD.Row> list) {
      float[] array = new float[list.size()];

      for (int index3 = 0; index3 < list.size(); index3++) {
         array[index3] = this.rowSortWidth((ModuleListHUD.Row)list.get(index3));
      }

      for (int index = list.size() - 1; index > 0; index--) {
         boolean swapped = false;

         for (int index2 = 0; index2 < index; index2++) {
            if (array[index2] < array[index2 + 1]) {
               ModuleListHUD.Row row = (ModuleListHUD.Row)list.get(index2);
               list.set(index2, (ModuleListHUD.Row)list.get(index2 + 1));
               list.set(index2 + 1, row);
               float swapValue = array[index2];
               array[index2] = array[index2 + 1];
               array[index2 + 1] = swapValue;
               swapped = true;
            }
         }

         if (!swapped) {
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

   private float clientTextWidth(String text, float fontSize) {
      return SkijaUi.textWidthWithFallback(text, fontSize, this.clientFontOverride());
   }

   private static List<String> fontChoices() {
      ArrayList list = new ArrayList<>(SkijaUi.availableFontNames());
      list.add(1, "Minecraft");
      return list;
   }

   private float vanillaWidth(ModuleListHUD.Row row) {
      int nameWidth = this.mc.font.width(row.name());
      return row.suffix().isBlank() ? nameWidth : nameWidth + this.mc.font.width(row.suffix());
   }

   private static String splitName(String text) {
      return text.replaceAll("(?<=[a-z])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])", " ");
   }

   private static int withAlpha(int color, float alpha) {
      int alphaByte = Math.max(0, Math.min(255, Math.round((color >>> 24 & 0xFF) * alpha)));
      return alphaByte << 24 | color & 16777215;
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
