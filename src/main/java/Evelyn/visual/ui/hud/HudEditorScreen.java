package Evelyn.visual.ui.hud;

import Evelyn.visual.event.EventBus;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.FlowerPortRuntime;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.notification.NotificationManager;
import Evelyn.visual.notification.NotificationType;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.Setting;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.FontSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.setting.settings.StringSetting;
import Evelyn.visual.ui.SkijaScreen;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismStyle;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HudEditorScreen extends Screen implements SkijaScreen {
   private static final float EDGE_MARGIN = 6.0F;
   private static final float SIDEBAR_WIDTH = 150.0F;
   private static final float SIDEBAR_HEADER = 22.0F;
   private static final float SIDEBAR_FOOTER = 5.0F;
   private static final float MAX_SIDEBAR_BODY = 280.0F;
   private static final float SETTING_HEIGHT = 13.0F;
   private static final float NUMBER_HEIGHT = 18.0F;
   private static final float COLOR_CHANNEL_HEIGHT = 9.0F;
   private static final float BUTTON_WIDTH = 54.0F;
   private static final float BUTTON_HEIGHT = 20.0F;
   private static final float ITEM_LABEL_HEIGHT = 11.0F;
   private static final float SETTING_FONT = 7.0F;
   private static final float SCROLL_STEP = 20.0F;
   private static final float DETACH_GAP = 10.0F;
   private static final int TRACK = UiTheme.argb(255, 67, 71, 82);
   private static final int[] CHANNEL_COLORS = new int[]{
      UiTheme.argb(255, 232, 84, 84), UiTheme.argb(255, 84, 218, 117), UiTheme.argb(255, 84, 151, 235), UiTheme.argb(255, 226, 228, 233)
   };
   private static final String[] CHANNEL_LABELS = new String[]{"R", "G", "B", "A"};
   private float sidebarX = Float.NaN;
   private float sidebarY = Float.NaN;
   private float sidebarScroll;
   private float inspectorProgress;
   private long lastFrameNanos = System.nanoTime();
   private EpsilonHudModule selectedModule;
   private int mouseX;
   private int mouseY;
   private HudEditorScreen.EditorItem dragging;
   private List<HudEditorScreen.GroupDragOffset> draggingMembers = List.of();
   private float dragOffsetX;
   private float dragOffsetY;
   private Setting<?> draggingNumber;
   private ColorSetting draggingColor;
   private int draggingColorChannel = -1;
   private float draggingTrackX;
   private float draggingTrackWidth;
   private StringSetting editingString;
   private ColorSetting editingColor;
   private Color colorBeforeEdit;
   private String editText = "";
   private int editCursor;
   private boolean selectAll;
   private boolean modulesOpen = true;
   private float moduleScroll;
   private static final float MODULE_LIST_WIDTH = 144.0F;
   private static final float MODULE_ROW = 18.0F;

   public HudEditorScreen() {
      super(Component.literal("Evelyn HUD Editor"));
   }

   protected void init() {
      this.lastFrameNanos = System.nanoTime();
   }

   public void extractBackground(GuiGraphicsExtractor graphics, int var2, int var3, float var4) {
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int var2, int var3, float var4) {
      this.mouseX = var2;
      this.mouseY = var3;
      if (this.minecraft.player != null) {
         for (EpsilonHudModule epsilonHudModule : this.hudModules()) {
            if (epsilonHudModule instanceof LegacyHudModule legacyHudModule && legacyHudModule.element() != null && epsilonHudModule.isEnabled() && legacyHudModule.element().isElementVisible()) {
               legacyHudModule.element().renderElement(graphics, var4);
            }
         }
      }

      if (SkijaRenderer.hasFailed()) {
         graphics.fill(6, 6, 244, 26, -704116213);
         graphics.text(this.font, "Skija renderer failed - check latest.log", 11, 14, UiTheme.TEXT, false);
      }
   }

   @Override
   public void renderSkija(Canvas canvas) {
      if (MenuThemes.isPrism()) {
         PrismStyle.editorGrid(canvas, this.width, this.height, this.mouseX, this.mouseY);
      }

      EventBus.INSTANCE
         .postTo(
            new Render2DEvent(canvas, this.width, this.height, this.minecraft.getWindow().getGuiScale()),
            value -> value instanceof EpsilonHudModule || value == HudFusionManager.INSTANCE
         );
      List<HudEditorScreen.EditorItem> list = this.items();
      this.updateInspector(list);

      for (HudEditorScreen.EditorItem editorItem : list) {
         this.drawItem(canvas, editorItem, this.selectedModule != null && editorItem.members().contains(this.selectedModule));
      }

      if (this.selectedModule != null) {
         this.drawSidebar(canvas);
      }

      this.drawModuleList(canvas);
      this.drawActions(canvas);
   }

   private float moduleListHeight() {
      return Math.max(18.0F, Math.min(this.height - 66, this.hudModules().size() * 18.0F));
   }

   private void drawModuleList(Canvas canvas) {
      if (MenuThemes.isPrism()) {
         PrismStyle.glass(canvas, 8.0F, 8.0F, 144.0F, 20.0F, 4.0F, this.mouseX, this.mouseY, 1.0F, false);
      } else {
         SkijaUi.rounded(canvas, 8.0F, 8.0F, 144.0F, 20.0F, 3.0F, UiTheme.withAlpha(UiTheme.SURFACE, 230));
      }

      SkijaUi.boldText(canvas, this.modulesOpen ? "HUD MODULES  [-]" : "HUD MODULES  [+]", 14.0F, 8.0F, 20.0F, UiTheme.TEXT, 7.5F);
      if (this.modulesOpen) {
         float var2 = this.moduleListHeight();
         if (MenuThemes.isPrism()) {
            PrismStyle.glass(canvas, 8.0F, 28.0F, 144.0F, var2, 4.0F, this.mouseX, this.mouseY, 0.95F, false);
         } else {
            SkijaUi.rounded(canvas, 8.0F, 28.0F, 144.0F, var2, 3.0F, UiTheme.withAlpha(UiTheme.SURFACE, 225));
         }

         int var3 = canvas.save();

         try {
            canvas.clipRect(Rect.makeXYWH(8.0F, 28.0F, 144.0F, var2));
            List list = this.hudModules();

            for (int index = 0; index < list.size(); index++) {
               EpsilonHudModule epsilonHudModule = (EpsilonHudModule)list.get(index);
               float var7 = 28.0F + index * 18.0F - this.moduleScroll;
               if (!(var7 + 18.0F < 28.0F) && !(var7 >= 28.0F + var2)) {
                  if (epsilonHudModule == this.selectedModule) {
                     SkijaUi.rounded(canvas, 10.0F, var7 + 1.0F, 140.0F, 16.0F, 2.0F, UiTheme.withAlpha(UiTheme.accent(), 55));
                  }

                  SkijaUi.rounded(canvas, 14.0F, var7 + 5.0F, 8.0F, 8.0F, 2.0F, epsilonHudModule.isEnabled() ? UiTheme.accent() : TRACK);
                  SkijaUi.text(
                     canvas,
                     HudRenderUtil.fit(epsilonHudModule.displayName(), 111.0F, 7.5F, false),
                     27.0F,
                     var7,
                     18.0F,
                     epsilonHudModule.isEnabled() ? UiTheme.TEXT : UiTheme.TEXT_MUTED,
                     7.5F
                  );
               }
            }
         } finally {
            canvas.restoreToCount(var3);
         }
      }
   }

   private boolean clickModuleList(float var1, float var2, int var3) {
      if (contains(
         var1, var2, 8.0F, 8.0F, 144.0F, 20.0F
      )) {
         if (var3 == 0) {
            this.modulesOpen = !this.modulesOpen;
         }

         return true;
      } else if (this.modulesOpen
         && contains(var1, var2, 8.0F, 28.0F, 144.0F, this.moduleListHeight())
         )
       {
         int var4 = (int)((var2 - 28.0F + this.moduleScroll) / 18.0F);
         List list = this.hudModules();
         if (var4 >= 0 && var4 < list.size()) {
            EpsilonHudModule epsilonHudModule = (EpsilonHudModule)list.get(var4);
            if (var3 == 0 && var1 < 25.0F) {
               epsilonHudModule.toggle();
               if (HUD.INSTANCE.componentSetting(epsilonHudModule) != null) {
                  HUD.INSTANCE.captureChildStates();
               }

               if (!epsilonHudModule.isEnabled() && this.selectedModule == epsilonHudModule) {
                  this.selectedModule = null;
               }
            } else if (var3 == 0 || var3 == 1) {
               if (!epsilonHudModule.isEnabled()) {
                  epsilonHudModule.setEnabled(true);
               }

               if (HUD.INSTANCE.componentSetting(epsilonHudModule) != null) {
                  HUD.INSTANCE.captureChildStates();
               }

               this.selectModule(epsilonHudModule);
               this.modulesOpen = false;
            }
         }

         return true;
      } else {
         return false;
      }
   }

   private void updateInspector(List<HudEditorScreen.EditorItem> list2) {
      long var2 = System.nanoTime();
      float var4 = Math.min(
         0.08F, Math.max(0.0F, (float)(var2 - this.lastFrameNanos) / 1e+09F)
      );
      this.lastFrameNanos = var2;
      if (this.selectedModule == null) {
         this.inspectorProgress = approach(this.inspectorProgress, 0.0F, var4, 14.0F);
      } else {
         HudEditorScreen.EditorItem editorItem2 = null;

         for (HudEditorScreen.EditorItem editorItem : list2) {
            if (editorItem.module() == this.selectedModule) {
               editorItem2 = editorItem;
               break;
            }
         }

         if (editorItem2 == null) {
            this.selectedModule = null;
            this.inspectorProgress = 0.0F;
         } else {
            List list = this.buildSlots();
            float var14 = 22.0F + this.sidebarBodyHeight(list) + 5.0F;
            float var8 = 8.0F;
            float var9 = editorItem2.x() + editorItem2.width() + var8;
            float var10 = editorItem2.x() - 150.0F - var8;
            float var11;
            if (var9 + 150.0F <= this.width - 6.0F) {
               var11 = var9;
            } else if (var10 >= 6.0F) {
               var11 = var10;
            } else {
               var11 = HudRenderUtil.clamp(
                  var9,
                  6.0F,
                  Math.max(6.0F, this.width - 150.0F - 6.0F)
               );
            }

            float var12 = HudRenderUtil.clamp(
               editorItem2.y(), 6.0F, Math.max(6.0F, this.height - var14 - 6.0F)
            );
            if (!Float.isNaN(this.sidebarX) && !Float.isNaN(this.sidebarY)) {
               this.sidebarX = approach(this.sidebarX, var11, var4, 13.0F);
               this.sidebarY = approach(this.sidebarY, var12, var4, 13.0F);
            } else {
               this.sidebarX = var11;
               this.sidebarY = var12;
            }

            this.inspectorProgress = approach(this.inspectorProgress, 1.0F, var4, 14.0F);
            this.clampScroll(list);
         }
      }
   }

   private static float approach(float var0, float var1, float var2, float var3) {
      float var4 = var0 + (var1 - var0) * (1.0F - (float)Math.exp(-var3 * var2));
      return Math.abs(var1 - var4) < 0.001F ? var1 : var4;
   }

   private void drawSidebar(Canvas canvas) {
      List<HudEditorScreen.Slot> list = this.buildSlots();
      float var3 = this.sidebarBodyHeight(list);
      float var4 = 22.0F + var3 + 5.0F;
      int var5 = canvas.saveLayerAlpha(
         null,
         Math.round(255.0F * HudRenderUtil.clamp(this.inspectorProgress, 0.0F, 1.0F))
      );
      HudRenderUtil.panel(canvas, this.sidebarX, this.sidebarY, 150.0F, var4, 184);
      SkijaUi.fill(
         canvas,
         this.sidebarX + 1.0F,
         this.sidebarY + 22.0F - 1.0F,
         148.0F,
         1.0F,
         UiTheme.withAlpha(UiTheme.BORDER, 170)
      );
      SkijaUi.boldText(
         canvas,
         HudRenderUtil.fit(compactLabel(this.selectedModule), 136.0F, 7.2F, true),
         this.sidebarX + 7.0F,
         this.sidebarY,
         22.0F,
         UiTheme.TEXT,
         7.2F
      );
      float var6 = this.sidebarY + 22.0F;
      canvas.save();
      canvas.clipRect(Rect.makeXYWH(this.sidebarX, var6, 150.0F, var3));
      float var7 = var6 - this.sidebarScroll;

      for (HudEditorScreen.Slot slot : list) {
         float var10 = var7 + slot.y();
         if (!(var10 + slot.height() < var6) && !(var10 > var6 + var3)) {
            this.drawSettingRow(canvas, slot.setting(), var10, slot.height());
         }
      }

      canvas.restore();
      this.drawScrollbar(canvas, var6, var3, contentHeight(list));
      canvas.restoreToCount(var5);
   }

   private void drawSettingRow(Canvas canvas, Setting<?> setting, float var3, float var4) {
      boolean var5 = contains(this.mouseX, this.mouseY, this.sidebarX, var3, 150.0F, var4);
      if (var5) {
         SkijaUi.rounded(
            canvas,
            this.sidebarX + 4.0F,
            var3 + 1.0F,
            142.0F,
            Math.max(1.0F, var4 - 2.0F),
            3.0F,
            UiTheme.withAlpha(UiTheme.SURFACE_HOVER, 120)
         );
      }

      float var6 = setting instanceof ColorSetting
         ? 52.0F
         : (setting instanceof StringSetting && !(setting instanceof FontSetting) ? 64.0F : 74.0F);
      SkijaUi.text(
         canvas,
         HudRenderUtil.fit(setting.displayName(), var6, 7.0F, false),
         this.sidebarX + 8.0F,
         var3,
         13.0F,
         UiTheme.TEXT_MUTED,
         7.0F
      );
      if (setting instanceof BooleanSetting booleanSetting) {
         float var14 = this.sidebarX + 150.0F - 16.0F;
         SkijaUi.rounded(
            canvas,
            var14,
            var3 + 3.5F,
            9.0F,
            9.0F,
            2.0F,
            booleanSetting.get() ? UiTheme.accent() : TRACK
         );
      } else if (setting instanceof FontSetting fontSetting) {
         this.drawRight(
            canvas,
            HudRenderUtil.fit(fontSetting.displayValue(), 60.0F, 7.0F, false),
            var3,
            13.0F,
            UiTheme.accent(),
            7.0F
         );
      } else if (setting instanceof EnumSetting enumSetting) {
         this.drawRight(
            canvas,
            HudRenderUtil.fit(enumSetting.displayValue(), 60.0F, 7.0F, false),
            var3,
            13.0F,
            UiTheme.accent(),
            7.0F
         );
      } else if (setting instanceof IntSetting intSetting) {
         this.drawRight(canvas, Integer.toString(intSetting.get()), var3, 12.0F, UiTheme.TEXT, 7.0F);
         this.drawNumberTrack(canvas, var3, intSetting.fraction());
      } else if (setting instanceof DoubleSetting doubleSetting) {
         this.drawRight(
            canvas,
            trimZeros(String.format(Locale.ROOT, "%.2f", doubleSetting.get())),
            var3,
            12.0F,
            UiTheme.TEXT,
            7.0F
         );
         this.drawNumberTrack(canvas, var3, doubleSetting.fraction());
      } else if (setting instanceof ColorSetting colorSetting) {
         this.drawColor(canvas, colorSetting, var3);
      } else if (setting instanceof StringSetting stringSetting) {
         this.drawStringField(canvas, stringSetting, var3);
      } else if (setting instanceof ButtonSetting) {
         this.drawRight(canvas, "RUN", var3, 13.0F, UiTheme.accent(), 7.0F);
      }
   }

   private void drawStringField(Canvas canvas, StringSetting stringSetting, float var3) {
      boolean var4 = this.editingString == stringSetting;
      float var5 = this.sidebarX + 150.0F - 68.0F;
      float var6 = var3 + 1.5F;
      float var7 = 61.0F;
      float var8 = 11.0F;
      SkijaUi.rounded(canvas, var5, var6, var7, var8, 2.0F, var4 ? UiTheme.accent() : TRACK);
      SkijaUi.rounded(
         canvas,
         var5 + 1.0F,
         var6 + 1.0F,
         var7 - 2.0F,
         var8 - 2.0F,
         1.5F,
         UiTheme.withAlpha(UiTheme.SURFACE, 238)
      );
      String text3 = var4 ? this.editText : stringSetting.get();
      String text2 = text3.isEmpty() && !var4 ? "Empty" : text3;
      int var11 = text3.isEmpty() && !var4 ? UiTheme.TEXT_FAINT : UiTheme.TEXT;
      float var12 = var5 + 4.0F;
      float var13 = var7 - 8.0F;
      float var14 = 0.0F;
      if (var4) {
         int count = Math.max(0, Math.min(this.editCursor, text3.length()));
         var14 = Math.max(
            0.0F, SkijaUi.textWidth(text3.substring(0, count), 7.0F) - var13 + 1.0F
         );
      }

      canvas.save();
      canvas.clipRect(Rect.makeXYWH(var12, var6, var13, var8));
      if (var4 && this.selectAll && !text3.isEmpty()) {
         SkijaUi.fill(
            canvas,
            var12,
            var6 + 2.0F,
            Math.min(var13, SkijaUi.textWidth(text3, 7.0F)),
            var8 - 4.0F,
            UiTheme.withAlpha(UiTheme.accent(), 52)
         );
      }

      SkijaUi.text(canvas, text2, var12 - var14, var6, var8, var11, 7.0F);
      if (var4 && System.currentTimeMillis() / 500L % 2L == 0L) {
         float var16 = var12 - var14 + SkijaUi.textWidth(text3.substring(0, this.editCursor), 7.0F);
         SkijaUi.fill(
            canvas, var16, var6 + 2.0F, 1.0F, var8 - 4.0F, UiTheme.accent()
         );
      }

      canvas.restore();
   }

   private void drawNumberTrack(Canvas canvas, float var2, float var3) {
      float var4 = this.sidebarX + 13.0F;
      float var5 = 130.0F;
      float var6 = var2 + 18.0F - 4.0F;
      SkijaUi.fill(canvas, var4, var6, var5, 2.0F, TRACK);
      SkijaUi.fill(
         canvas,
         var4,
         var6,
         var5 * HudRenderUtil.clamp(var3, 0.0F, 1.0F),
         2.0F,
         UiTheme.accent()
      );
   }

   private void drawColor(Canvas canvas, ColorSetting colorSetting, float var3) {
      Color color = colorSetting.get();
      boolean var5 = this.editingColor == colorSetting;
      float var6 = this.sidebarX + 150.0F - 79.0F;
      float var7 = var3 + 1.5F;
      float var8 = 58.0F;
      float var9 = 11.0F;
      SkijaUi.rounded(canvas, var6, var7, var8, var9, 2.0F, var5 ? UiTheme.accent() : TRACK);
      SkijaUi.rounded(
         canvas,
         var6 + 1.0F,
         var7 + 1.0F,
         var8 - 2.0F,
         var9 - 2.0F,
         1.5F,
         UiTheme.withAlpha(UiTheme.SURFACE, 238)
      );
      String text3 = var5 ? this.editText : colorSetting.hex();
      float var11 = var6 + 3.0F;
      float var12 = var8 - 6.0F;
      float var13 = 0.0F;
      if (var5) {
         int count = Math.max(0, Math.min(this.editCursor, text3.length()));
         var13 = Math.max(
            0.0F, SkijaUi.textWidth(text3.substring(0, count), 7.0F) - var12 + 1.0F
         );
      }

      canvas.save();
      canvas.clipRect(Rect.makeXYWH(var11, var7, var12, var9));
      if (var5 && this.selectAll && !text3.isEmpty()) {
         SkijaUi.fill(
            canvas,
            var11,
            var7 + 2.0F,
            Math.min(var12, SkijaUi.textWidth(text3, 7.0F)),
            var9 - 4.0F,
            UiTheme.withAlpha(UiTheme.accent(), 52)
         );
      }

      SkijaUi.text(canvas, text3, var11 - var13, var7, var9, var5 ? UiTheme.TEXT : UiTheme.TEXT_MUTED, 7.0F);
      if (var5 && System.currentTimeMillis() / 500L % 2L == 0L) {
         float var22 = var11 - var13 + SkijaUi.textWidth(text3.substring(0, this.editCursor), 7.0F);
         SkijaUi.fill(
            canvas, var22, var7 + 2.0F, 1.0F, var9 - 4.0F, UiTheme.accent()
         );
      }

      canvas.restore();
      SkijaUi.rounded(
         canvas,
         this.sidebarX + 150.0F - 18.0F,
         var3 + 3.0F,
         11.0F,
         8.0F,
         2.0F,
         colorSetting.argb()
      );
      int[] array = new int[]{color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()};
      int var15 = colorSetting.allowAlpha() ? 4 : 3;

      for (int index = 0; index < var15; index++) {
         float var17 = var3 + 13.0F + index * 9.0F;
         SkijaUi.boldText(
            canvas,
            CHANNEL_LABELS[index],
            this.sidebarX + 13.0F,
            var17,
            9.0F,
            CHANNEL_COLORS[index],
            7.0F
         );
         float var18 = this.sidebarX + 22.0F;
         float var19 = 98.0F;
         SkijaUi.fill(canvas, var18, var17 + 3.5F, var19, 2.0F, TRACK);
         SkijaUi.fill(
            canvas,
            var18,
            var17 + 3.5F,
            var19 * array[index] / 255.0F,
            2.0F,
            CHANNEL_COLORS[index]
         );
         String text2 = Integer.toString(array[index]);
         float var21 = SkijaUi.textWidth(text2, 7.0F);
         SkijaUi.text(
            canvas,
            text2,
            this.sidebarX + 150.0F - 7.0F - var21,
            var17,
            9.0F,
            UiTheme.TEXT_MUTED,
            7.0F
         );
      }
   }

   private void drawRight(Canvas canvas, String text2, float var3, float var4, int var5, float var6) {
      float var7 = SkijaUi.textWidth(text2, var6);
      SkijaUi.text(canvas, text2, this.sidebarX + 150.0F - 8.0F - var7, var3, var4, var5, var6);
   }

   private void drawScrollbar(Canvas canvas, float var2, float var3, float var4) {
      if (!(var4 <= var3) && !(var3 <= 0.0F)) {
         float var5 = Math.max(12.0F, var3 * var3 / var4);
         float var6 = var3 - var5;
         float var7 = var4 - var3;
         float var8 = var2 + (var7 <= 0.0F ? 0.0F : this.sidebarScroll / var7 * var6);
         SkijaUi.fill(
            canvas,
            this.sidebarX + 150.0F - 2.5F,
            var2,
            2.0F,
            var3,
            UiTheme.withAlpha(UiTheme.BORDER, 120)
         );
         SkijaUi.fill(
            canvas,
            this.sidebarX + 150.0F - 2.5F,
            var8,
            2.0F,
            var5,
            UiTheme.accent()
         );
      }
   }

   private void drawItem(Canvas canvas, HudEditorScreen.EditorItem editorItem, boolean var3) {
      boolean var4 = editorItem.contains(this.mouseX, this.mouseY);
      int var5 = !var3 && !var4 ? UiTheme.withAlpha(editorItem.color(), 176) : editorItem.color();
      drawOutline(
         canvas,
         editorItem.x() - 1.0F,
         editorItem.y() - 1.0F,
         editorItem.width() + 2.0F,
         editorItem.height() + 2.0F,
         var5
      );
      this.drawItemLabel(canvas, editorItem, var5, var3);
   }

   private void drawItemLabel(Canvas canvas, HudEditorScreen.EditorItem editorItem, int var3, boolean var4) {
      String text = HudRenderUtil.fit(editorItem.label(), 92.0F, 6.4F, true);
      float var6 = Math.max(18.0F, SkijaUi.boldTextWidth(text, 6.4F) + 7.0F);
      float var7 = HudRenderUtil.clamp(editorItem.x(), 0.0F, Math.max(0.0F, this.width - var6));
      float var8;
      if (editorItem.y() >= 13.0F) {
         var8 = editorItem.y() - 11.0F - 2.0F;
      } else if (editorItem.y() + editorItem.height() + 11.0F + 2.0F <= this.height) {
         var8 = editorItem.y() + editorItem.height() + 2.0F;
      } else if (editorItem.x() + editorItem.width() + var6 + 2.0F <= this.width) {
         var7 = editorItem.x() + editorItem.width() + 2.0F;
         var8 = HudRenderUtil.clamp(editorItem.y(), 0.0F, Math.max(0.0F, this.height - 11.0F));
      } else if (editorItem.x() >= var6 + 2.0F) {
         var7 = editorItem.x() - var6 - 2.0F;
         var8 = HudRenderUtil.clamp(editorItem.y(), 0.0F, Math.max(0.0F, this.height - 11.0F));
      } else {
         var8 = HudRenderUtil.clamp(editorItem.y(), 0.0F, Math.max(0.0F, this.height - 11.0F));
      }

      SkijaUi.fill(canvas, var7, var8, var6, 11.0F, UiTheme.withAlpha(UiTheme.SURFACE, var4 ? 218 : 184));
      drawOutline(canvas, var7, var8, var6, 11.0F, var3);
      SkijaUi.boldText(
         canvas, text, var7 + 3.5F, var8, 11.0F, UiTheme.TEXT, 6.4F
      );
   }

   private static void drawOutline(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         SkijaUi.fill(canvas, var1, var2, var3, 1.0F, var5);
         SkijaUi.fill(
            canvas, var1, var2 + Math.max(0.0F, var4 - 1.0F), var3, 1.0F, var5
         );
         if (var4 > 2.0F) {
            SkijaUi.fill(canvas, var1, var2 + 1.0F, 1.0F, var4 - 2.0F, var5);
            SkijaUi.fill(
               canvas,
               var1 + Math.max(0.0F, var3 - 1.0F),
               var2 + 1.0F,
               1.0F,
               var4 - 2.0F,
               var5
            );
         }
      }
   }

   private void drawActions(Canvas canvas) {
      float var2 = this.width - 8.0F - 54.0F;
      float var3 = var2 - 5.0F - 54.0F;
      float var4 = this.height - 8.0F - 20.0F;
      this.drawButton(
         canvas, var3, var4, "RESET", false, contains(this.mouseX, this.mouseY, var3, var4, 54.0F, 20.0F)
      );
      this.drawButton(
         canvas, var2, var4, "DONE", true, contains(this.mouseX, this.mouseY, var2, var4, 54.0F, 20.0F)
      );
   }

   private void drawButton(Canvas canvas, float var2, float var3, String text, boolean var5, boolean var6) {
      int var7 = var5 ? UiTheme.accent() : UiTheme.withAlpha(UiTheme.BORDER, 210);
      int var8 = var6 ? UiTheme.withAlpha(UiTheme.CONTROL_HOVER, 218) : UiTheme.withAlpha(UiTheme.SURFACE, 184);
      SkijaUi.rounded(canvas, var2, var3, 54.0F, 20.0F, 3.0F, var7);
      SkijaUi.rounded(
         canvas,
         var2 + 1.0F,
         var3 + 1.0F,
         52.0F,
         18.0F,
         2.0F,
         var8
      );
      float var9 = SkijaUi.boldTextWidth(text, 6.8F);
      SkijaUi.boldText(
         canvas,
         text,
         var2 + (54.0F - var9) * 0.5F,
         var3,
         20.0F,
         var5 ? UiTheme.TEXT : UiTheme.TEXT_MUTED,
         6.8F
      );
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean var2) {
      float var3 = (float)event.x();
      float var4 = (float)event.y();
      this.finishTextEditing();
      if (this.clickModuleList(var3, var4, event.button())) {
         return true;
      }

      if (this.clickSidebar(var3, var4, event.button())) {
         return true;
      }

      float var5 = this.width - 8.0F - 54.0F;
      float var6 = var5 - 5.0F - 54.0F;
      float var7 = this.height - 8.0F - 20.0F;
      if (contains(var3, var4, var5, var7, 54.0F, 20.0F)) {
         if (event.button() == 0) {
            this.onClose();
         }

         return true;
      } else if (contains(var3, var4, var6, var7, 54.0F, 20.0F)) {
         if (event.button() == 0) {
            this.resetPositions();
         }

         return true;
      } else {
         List list = this.items();

         for (int index = list.size() - 1; index >= 0; index--) {
            HudEditorScreen.EditorItem editorItem = (HudEditorScreen.EditorItem)list.get(index);
            if (editorItem.contains(var3, var4)) {
               if (event.button() == 1) {
                  this.selectModule(editorItem.module());
                  if (editorItem.members().size() > 1) {
                     this.detachGroup(editorItem);
                     return true;
                  }

                  for (EpsilonHudModule epsilonHudModule2 : editorItem.members()) {
                     epsilonHudModule2.resetPosition();
                  }

                  if (editorItem.module() instanceof Notifications notifications) {
                     notifications.position.reset();
                  }

                  return true;
               }

               if (event.button() == 0) {
                  this.selectModule(editorItem.module());
                  if (!editorItem.module().canDrag()) {
                     return true;
                  }

                  this.dragging = editorItem;
                  this.dragOffsetX = var3 - editorItem.x();
                  this.dragOffsetY = var4 - editorItem.y();
                  this.draggingMembers = new ArrayList<>();

                  for (EpsilonHudModule epsilonHudModule : editorItem.members()) {
                     this.draggingMembers
                        .add(new HudEditorScreen.GroupDragOffset(epsilonHudModule, epsilonHudModule.hudX(this.width) - editorItem.x(), epsilonHudModule.hudY(this.height) - editorItem.y()));
                  }

                  if (editorItem.module() instanceof Notifications notifications2) {
                     notifications2.useCustomPosition();
                  }

                  return true;
               }
            }
         }

         return super.mouseClicked(event, var2);
      }
   }

   private void selectModule(EpsilonHudModule epsilonHudModule) {
      if (this.selectedModule != epsilonHudModule) {
         this.finishTextEditing();
         boolean var2 = this.selectedModule == null;
         this.selectedModule = epsilonHudModule;
         this.sidebarScroll = 0.0F;
         this.draggingNumber = null;
         this.draggingColor = null;
         this.draggingColorChannel = -1;
         this.inspectorProgress = var2 ? 0.0F : Math.min(this.inspectorProgress, 0.72F);
      }
   }

   private boolean clickSidebar(float var1, float var2, int var3) {
      List<HudEditorScreen.Slot> list = this.buildSlots();
      float var5 = this.sidebarBodyHeight(list);
      float var6 = 22.0F + var5 + 5.0F;
      if (!contains(var1, var2, this.sidebarX, this.sidebarY, 150.0F, var6)) {
         return false;
      }

      float var7 = this.sidebarY + 22.0F;
      if (var2 < var7) {
         return true;
      }

      if (var2 >= var7 + var5) {
         return true;
      }

      float var8 = var2 - var7 + this.sidebarScroll;

      for (HudEditorScreen.Slot slot : list) {
         if (!(var8 < slot.y()) && !(var8 >= slot.y() + slot.height())) {
            float var11 = var8 - slot.y();
            this.clickSetting(slot.setting(), var1, var11, var3);
            this.clampScroll(list);
            return true;
         }
      }

      return true;
   }

   private void clickSetting(Setting<?> setting, float var2, float var3, int var4) {
      if (setting instanceof BooleanSetting booleanSetting) {
         if (var4 == 0 || var4 == 1) {
            booleanSetting.toggle();
         }
      } else if (setting instanceof FontSetting fontSetting) {
         fontSetting.cycle(var4 == 1 ? -1 : 1);
      } else if (setting instanceof EnumSetting enumSetting) {
         enumSetting.cycle(var4 == 1 ? -1 : 1);
      } else if (setting instanceof IntSetting intSetting) {
         if (var4 == 1) {
            intSetting.set(intSetting.get() - intSetting.step());
         } else if (var4 == 0) {
            this.beginNumberDrag(setting, this.sidebarX + 13.0F, 130.0F, var2);
         }
      } else if (setting instanceof DoubleSetting doubleSetting) {
         if (var4 == 1) {
            doubleSetting.set(doubleSetting.get() - doubleSetting.step());
         } else if (var4 == 0) {
            this.beginNumberDrag(setting, this.sidebarX + 13.0F, 130.0F, var2);
         }
      } else if (setting instanceof ColorSetting colorSetting) {
         if (var4 == 1) {
            colorSetting.reset();
         } else if (var4 == 0
            && var3 < 13.0F
            && var2 >= this.sidebarX + 150.0F - 79.0F
            && var2 < this.sidebarX + 150.0F - 21.0F) {
            this.focusColor(colorSetting);
         } else if (var4 == 0 && var3 >= 13.0F) {
            int var13 = (int)((var3 - 13.0F) / 9.0F);
            int var14 = colorSetting.allowAlpha() ? 4 : 3;
            if (var13 >= 0 && var13 < var14) {
               this.draggingColor = colorSetting;
               this.draggingColorChannel = var13;
               this.draggingTrackX = this.sidebarX + 22.0F;
               this.draggingTrackWidth = 98.0F;
               this.updateColor(var2);
            }
         }
      } else if (setting instanceof StringSetting stringSetting) {
         if (var4 == 1) {
            stringSetting.reset();
         } else if (var4 == 0) {
            this.editingString = stringSetting;
            this.editingColor = null;
            this.colorBeforeEdit = null;
            this.editText = stringSetting.get();
            this.editCursor = this.editText.length();
            this.selectAll = false;
         }
      } else if (setting instanceof ButtonSetting buttonSetting && var4 == 0) {
         buttonSetting.press();
      }
   }

   public boolean keyPressed(KeyEvent keyEvent) {
      if (this.editingString == null && this.editingColor == null) {
         return super.keyPressed(keyEvent);
      }

      if (keyEvent.key() == 256 || keyEvent.key() == 257 || keyEvent.key() == 335) {
         this.finishTextEditing();
         return true;
      }

      if (keyEvent.isSelectAll()) {
         this.selectAll = true;
         this.editCursor = this.editText.length();
         return true;
      }

      if (keyEvent.isCopy()) {
         this.minecraft.keyboardHandler.setClipboard(this.editText);
         return true;
      }

      if (keyEvent.isCut()) {
         this.minecraft.keyboardHandler.setClipboard(this.editText);
         this.editText = "";
         this.editCursor = 0;
         this.selectAll = false;
         this.applyStringEditing();
         return true;
      }

      if (keyEvent.isPaste()) {
         this.insertStringText(this.minecraft.keyboardHandler.getClipboard());
         return true;
      }

      switch (keyEvent.key()) {
         case 259:
            if (this.selectAll) {
               this.editText = "";
               this.editCursor = 0;
            } else if (this.editCursor > 0) {
               int var3 = previousIndex(this.editText, this.editCursor);
               this.editText = this.editText.substring(0, var3) + this.editText.substring(this.editCursor);
               this.editCursor = var3;
            }

            this.applyStringEditing();
            break;
         case 260:
         case 264:
         case 265:
         case 266:
         case 267:
         default:
            return super.keyPressed(keyEvent);
         case 261:
            if (this.selectAll) {
               this.editText = "";
               this.editCursor = 0;
            } else if (this.editCursor < this.editText.length()) {
               int var2 = nextIndex(this.editText, this.editCursor);
               this.editText = this.editText.substring(0, this.editCursor) + this.editText.substring(var2);
            }

            this.applyStringEditing();
            break;
         case 262:
            this.editCursor = nextIndex(this.editText, this.editCursor);
            break;
         case 263:
            this.editCursor = previousIndex(this.editText, this.editCursor);
            break;
         case 268:
            this.editCursor = 0;
            break;
         case 269:
            this.editCursor = this.editText.length();
      }

      this.selectAll = false;
      return true;
   }

   public boolean charTyped(CharacterEvent characterEvent) {
      if ((this.editingString != null || this.editingColor != null) && characterEvent.isAllowedChatCharacter()) {
         this.insertStringText(characterEvent.codepointAsString());
         return true;
      } else {
         return super.charTyped(characterEvent);
      }
   }

   private void insertStringText(String text) {
      if (text != null && !text.isEmpty()) {
         String text2 = text.replace('\n', ' ').replace("\r", "");
         if (this.selectAll) {
            this.editText = "";
            this.editCursor = 0;
         }

         int var3 = this.editingColor != null ? 9 : 64;
         int count = var3 - this.editText.length();
         if (count > 0) {
            if (text2.length() > count) {
               text2 = text2.substring(0, count);
            }

            this.editText = this.editText.substring(0, this.editCursor) + text2 + this.editText.substring(this.editCursor);
            this.editCursor = this.editCursor + text2.length();
            this.selectAll = false;
            this.applyStringEditing();
         }
      }
   }

   private void applyStringEditing() {
      if (this.editingString != null) {
         this.editingString.set(this.editText);
      } else if (this.editingColor != null) {
         Color color = this.editingColor.parseHex(this.editText);
         if (color != null) {
            this.editingColor.set(color);
         }
      }
   }

   private void focusColor(ColorSetting colorSetting) {
      this.editingString = null;
      this.editingColor = colorSetting;
      this.colorBeforeEdit = colorSetting.get();
      this.editText = colorSetting.hex();
      this.editCursor = this.editText.length();
      this.selectAll = true;
   }

   private void finishTextEditing() {
      if (this.editingColor != null) {
         Color color = this.editingColor.parseHex(this.editText);
         this.editingColor.set(color != null ? color : this.colorBeforeEdit);
      } else {
         this.applyStringEditing();
      }

      this.editingString = null;
      this.editingColor = null;
      this.colorBeforeEdit = null;
      this.editText = "";
      this.editCursor = 0;
      this.selectAll = false;
   }

   private static int previousIndex(String text, int var1) {
      return var1 <= 0 ? 0 : text.offsetByCodePoints(var1, -1);
   }

   private static int nextIndex(String text, int var1) {
      return var1 >= text.length() ? text.length() : text.offsetByCodePoints(var1, 1);
   }

   private void beginNumberDrag(Setting<?> setting, float var2, float var3, float var4) {
      this.draggingNumber = setting;
      this.draggingTrackX = var2;
      this.draggingTrackWidth = var3;
      this.updateNumber(var4);
   }

   private void updateNumber(float var1) {
      float var2 = HudRenderUtil.clamp((var1 - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F);
      if (this.draggingNumber instanceof IntSetting intSetting) {
         double var9 = Math.round((intSetting.max() - intSetting.min()) * var2 / intSetting.step());
         intSetting.set((int)Math.round(intSetting.min() + var9 * intSetting.step()));
      } else if (this.draggingNumber instanceof DoubleSetting doubleSetting) {
         double var11 = doubleSetting.min() + (doubleSetting.max() - doubleSetting.min()) * var2;
         double var7 = Math.round((var11 - doubleSetting.min()) / doubleSetting.step());
         doubleSetting.set(doubleSetting.min() + var7 * doubleSetting.step());
      }
   }

   private void updateColor(float var1) {
      if (this.draggingColor != null && this.draggingColorChannel >= 0) {
         int var2 = Math.round(
            HudRenderUtil.clamp((var1 - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F)
               * 255.0F
         );
         Color color = this.draggingColor.get();
         int var4 = this.draggingColorChannel == 0 ? var2 : color.getRed();
         int var5 = this.draggingColorChannel == 1 ? var2 : color.getGreen();
         int var6 = this.draggingColorChannel == 2 ? var2 : color.getBlue();
         int var7 = this.draggingColorChannel == 3 ? var2 : color.getAlpha();
         this.draggingColor.set(new Color(var4, var5, var6, var7));
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double var2, double var4) {
      if (this.draggingNumber != null) {
         this.updateNumber((float)event.x());
         return true;
      }

      if (this.draggingColor != null) {
         this.updateColor((float)event.x());
         return true;
      }

      if (this.dragging == null) {
         return super.mouseDragged(event, var2, var4);
      }

      float var6 = (float)event.x() - this.dragOffsetX;
      float var7 = (float)event.y() - this.dragOffsetY;
      HudEditorScreen.SnapPoint snapPoint = this.snapPosition(this.dragging, var6, var7);

      for (HudEditorScreen.GroupDragOffset groupDragOffset : this.draggingMembers) {
         groupDragOffset.module().moveTo(snapPoint.x() + groupDragOffset.offsetX(), snapPoint.y() + groupDragOffset.offsetY(), this.width, this.height);
      }

      if (this.dragging.module() instanceof Notifications notifications) {
         notifications.useCustomPosition();
      }

      return true;
   }

   private HudEditorScreen.SnapPoint snapPosition(HudEditorScreen.EditorItem editorItem2, float var2, float var3) {
      float var4 = 7.0F;
      float var5 = var2;
      float var6 = var3;
      float var7 = var4 + 1.0F;
      float var8 = var4 + 1.0F;

      for (HudEditorScreen.EditorItem editorItem : this.items()) {
         if (!editorItem2.members().contains(editorItem.module())) {
            if (rangesOverlap(var3, editorItem2.height(), editorItem.y(), editorItem.height())) {
               float[] array = new float[]{editorItem.x() + editorItem.width(), editorItem.x() - editorItem2.width()};

               for (int index = 0; index < array.length; index++) {
                  float var13 = Math.abs(var2 - array[index]);
                  if (var13 <= var4 && var13 < var7) {
                     HudEditorScreen.CompactAttachment compactAttachment2 = this.compactAttachment(editorItem2, editorItem, index == 0);
                     var5 = compactAttachment2 == null ? array[index] : compactAttachment2.x();
                     var7 = var13;
                     if (compactAttachment2 != null) {
                        var6 = compactAttachment2.y();
                        var8 = 0.0F;
                     }
                  }
               }
            }

            float[] array2 = new float[]{
               editorItem.x(), editorItem.x() + (editorItem.width() - editorItem2.width()) * 0.5F, editorItem.x() + editorItem.width() - editorItem2.width()
            };

            for (float var15 : array2) {
               float var16 = Math.abs(var2 - var15);
               if (var16 <= var4 && var16 < var7) {
                  var5 = var15;
                  var7 = var16;
               }
            }

            if (rangesOverlap(var2, editorItem2.width(), editorItem.x(), editorItem.width())) {
               float[] array4 = new float[]{editorItem.y() + editorItem.height(), editorItem.y() - editorItem2.height()};

               for (float var30 : array4) {
                  float var17 = Math.abs(var3 - var30);
                  if (var17 <= var4 && var17 < var8) {
                     var6 = var30;
                     var8 = var17;
                  }
               }
            }

            float[] array3 = new float[]{
               editorItem.y(), editorItem.y() + (editorItem.height() - editorItem2.height()) * 0.5F, editorItem.y() + editorItem.height() - editorItem2.height()
            };

            for (float var31 : array3) {
               float var32 = Math.abs(var3 - var31);
               if (var32 <= var4 && var32 < var8) {
                  var6 = var31;
                  var8 = var32;
               }
            }
         }
      }

      return new HudEditorScreen.SnapPoint(var5, var6);
   }

   private HudEditorScreen.CompactAttachment compactAttachment(HudEditorScreen.EditorItem editorItem2, HudEditorScreen.EditorItem editorItem, boolean var3) {
      if (editorItem2.members().size() == 1
         && HudFusionManager.compactReadout(editorItem2.module())
         && !editorItem.members().stream().anyMatch(epsilonHudModule2 -> !HudFusionManager.compactReadout(epsilonHudModule2))) {
         EpsilonHudModule epsilonHudModule = this.edgeMember(editorItem, var3);
         float var5 = var3 ? epsilonHudModule.hudX(this.width) + epsilonHudModule.hudWidth(this.width) : epsilonHudModule.hudX(this.width) - editorItem2.module().hudWidth(this.width);
         return new HudEditorScreen.CompactAttachment(var5, epsilonHudModule.hudY(this.height));
      } else {
         return null;
      }
   }

   private EpsilonHudModule edgeMember(HudEditorScreen.EditorItem editorItem, boolean var2) {
      if (editorItem.members().size() == 1) {
         return editorItem.module();
      }

      HudFusionManager.FusionSelection fusionSelection = HudFusionManager.selection(editorItem.module(), this.width, this.height);
      EpsilonHudModule epsilonHudModule2 = editorItem.members().getFirst();
      float var5 = var2 ? fusionSelection.cellBounds(epsilonHudModule2).getRight() : fusionSelection.cellBounds(epsilonHudModule2).getLeft();

      for (int index = 1; index < editorItem.members().size(); index++) {
         EpsilonHudModule epsilonHudModule = editorItem.members().get(index);
         Rect rect = fusionSelection.cellBounds(epsilonHudModule);
         float var9 = var2 ? rect.getRight() : rect.getLeft();
         if (var2 && var9 > var5 || !var2 && var9 < var5) {
            epsilonHudModule2 = epsilonHudModule;
            var5 = var9;
         }
      }

      return epsilonHudModule2;
   }

   private void detachGroup(HudEditorScreen.EditorItem editorItem) {
      ArrayList<EpsilonHudModule> list = new ArrayList<>(editorItem.members());
      HudFusionManager.FusionSelection fusionSelection = HudFusionManager.selection(editorItem.module(), this.width, this.height);
      list.sort((var1x, var2x) -> Float.compare(fusionSelection.cellBounds(var1x).getLeft(), fusionSelection.cellBounds(var2x).getLeft()));
      float count = 10.0F * Math.max(0, list.size() - 1);

      for (EpsilonHudModule epsilonHudModule2 : list) {
         count += epsilonHudModule2.hudWidth(this.width);
      }

      float var10 = HudRenderUtil.clamp(
         editorItem.x(), 6.0F, Math.max(6.0F, this.width - count - 6.0F)
      );
      float var11 = HudRenderUtil.clamp(
         editorItem.y(), 6.0F, Math.max(6.0F, this.height - editorItem.height() - 6.0F)
      );
      float var7 = var10;

      for (EpsilonHudModule epsilonHudModule : list) {
         epsilonHudModule.moveTo(var7, var11, this.width, this.height);
         var7 += epsilonHudModule.hudWidth(this.width) + 10.0F;
      }
   }

   private static boolean rangesOverlap(float var0, float var1, float var2, float var3) {
      return var0 < var2 + var3 && var0 + var1 > var2;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      boolean var2 = this.dragging != null || this.draggingNumber != null || this.draggingColor != null;
      this.dragging = null;
      this.draggingMembers = List.of();
      this.draggingNumber = null;
      this.draggingColor = null;
      this.draggingColorChannel = -1;
      return var2 || super.mouseReleased(event);
   }

   public boolean mouseScrolled(double var1, double var3, double var5, double var7) {
      if (this.modulesOpen
         && contains(var1, var3, 8.0F, 28.0F, 144.0F, this.moduleListHeight())
         )
       {
         this.moduleScroll = HudRenderUtil.clamp(
            this.moduleScroll - (float)var7 * 18.0F,
            0.0F,
            Math.max(0.0F, this.hudModules().size() * 18.0F - this.moduleListHeight())
         );
         return true;
      } else {
         List list = this.buildSlots();
         float var10 = this.sidebarBodyHeight(list);
         if (contains(var1, var3, this.sidebarX, this.sidebarY + 22.0F, 150.0F, var10)) {
            this.sidebarScroll = this.sidebarScroll - (float)var7 * 20.0F;
            this.clampScroll(list);
            return true;
         } else {
            return super.mouseScrolled(var1, var3, var5, var7);
         }
      }
   }

   private List<HudEditorScreen.Slot> buildSlots() {
      ArrayList<HudEditorScreen.Slot> list = new ArrayList<>();
      if (this.selectedModule == null) {
         return list;
      }

      float var2 = 0.0F;

      for (Setting setting : this.selectedModule.settings()) {
         if (!this.isHudPosition(this.selectedModule, setting) && setting.visible()) {
            float var5 = settingHeight(setting);
            list.add(new HudEditorScreen.Slot(setting, var2, var5));
            var2 += var5;
         }
      }

      return list;
   }

   private static float contentHeight(List<HudEditorScreen.Slot> list) {
      if (list.isEmpty()) {
         return 0.0F;
      }

      HudEditorScreen.Slot slot = (HudEditorScreen.Slot)list.get(list.size() - 1);
      return slot.y() + slot.height();
   }

   private float sidebarBodyHeight(List<HudEditorScreen.Slot> list) {
      float var2 = contentHeight(list);
      float var3 = Math.max(
         0.0F, this.height - 22.0F - 5.0F - 12.0F
      );
      return Math.min(var2, Math.min(280.0F, var3));
   }

   private static float settingHeight(Setting<?> setting) {
      if (setting instanceof IntSetting || setting instanceof DoubleSetting) {
         return 18.0F;
      } else {
         return setting instanceof ColorSetting colorSetting
            ? 13.0F + (colorSetting.allowAlpha() ? 4 : 3) * 9.0F
            : 13.0F;
      }
   }

   private void clampScroll(List<HudEditorScreen.Slot> list) {
      float var2 = Math.max(0.0F, contentHeight(list) - this.sidebarBodyHeight(list));
      this.sidebarScroll = HudRenderUtil.clamp(this.sidebarScroll, 0.0F, var2);
   }

   private boolean isHudPosition(EpsilonHudModule epsilonHudModule, Setting<?> setting) {
      return setting == epsilonHudModule.xPosition || setting == epsilonHudModule.yPosition;
   }

   private List<HudEditorScreen.EditorItem> items() {
      ArrayList<HudEditorScreen.EditorItem> list = new ArrayList<>();
      Set set = Collections.newSetFromMap(new IdentityHashMap());

      for (EpsilonHudModule epsilonHudModule : this.enabledModules()) {
         if (!set.contains(epsilonHudModule)) {
            HudFusionManager.FusionSelection fusionSelection = HudFusionManager.selection(epsilonHudModule, this.width, this.height);
            set.addAll(fusionSelection.members());
            if (fusionSelection.fused()) {
               Rect rect = fusionSelection.bounds();
               String text2 = fusionSelection.members()
                  .stream()
                  .map(HudEditorScreen::compactLabel)
                  .reduce((text, var1x) -> text + " + " + var1x)
                  .orElse(compactLabel(fusionSelection.owner()));
               list.add(
                  new HudEditorScreen.EditorItem(
                     fusionSelection.owner(),
                     List.copyOf(fusionSelection.members()),
                     text2,
                     rect.getLeft(),
                     rect.getTop(),
                     rect.getWidth(),
                     rect.getHeight(),
                     fusionSelection.owner().editorColor()
                  )
               );
            } else {
               float var11 = epsilonHudModule.hudWidth(this.width);
               float var12 = epsilonHudModule.hudHeight(this.height);
               float var8 = epsilonHudModule.hudX(this.width);
               float var9 = epsilonHudModule.hudY(this.height);
               if (epsilonHudModule instanceof Notifications notifications && !notifications.position.is(Notifications.Position.CUSTOM)) {
                  var8 = switch ((Notifications.Position)notifications.position.get()) {
                     case TOP_CENTER -> (this.width - var11) * 0.5F;
                     case TOP_LEFT, BOTTOM_LEFT -> 6.0F;
                     case TOP_RIGHT, BOTTOM_RIGHT -> this.width - var11 - 6.0F;
                     case CUSTOM -> var8;
                  };

                  var9 = switch ((Notifications.Position)notifications.position.get()) {
                     case TOP_CENTER, TOP_LEFT, TOP_RIGHT -> 6.0F;
                     case BOTTOM_LEFT, BOTTOM_RIGHT -> this.height - var12 - 6.0F;
                     case CUSTOM -> var9;
                  };
               }

               list.add(new HudEditorScreen.EditorItem(epsilonHudModule, List.of(epsilonHudModule), compactLabel(epsilonHudModule), var8, var9, var11, var12, epsilonHudModule.editorColor()));
            }
         }
      }

      if (this.selectedModule != null) {
         list.sort(Comparator.comparing(var1x -> var1x.members().contains(this.selectedModule)));
      }

      return list;
   }

   private List<EpsilonHudModule> enabledModules() {
      ArrayList list = new ArrayList();

      for (EpsilonHudModule epsilonHudModule : this.hudModules()) {
         if (epsilonHudModule.isEnabled()) {
            list.add(epsilonHudModule);
         }
      }

      return list;
   }

   private List<EpsilonHudModule> hudModules() {
      return ModuleManager.INSTANCE.hudModules();
   }

   private void resetPositions() {
      for (EpsilonHudModule epsilonHudModule : this.hudModules()) {
         epsilonHudModule.resetPosition();
      }

      Notifications.INSTANCE.position.reset();
   }

   private static String compactLabel(EpsilonHudModule epsilonHudModule) {
      return epsilonHudModule.editorLabel().replace(" HUD", "");
   }

   private static String trimZeros(String text) {
      int count = text.length();

      while (count > 0 && text.charAt(count - 1) == '0') {
         count--;
      }

      if (count > 0 && text.charAt(count - 1) == '.') {
         count--;
      }

      return text.substring(0, count);
   }

   private static boolean contains(double var0, double var2, float var4, float var5, float var6, float var7) {
      return var0 >= var4 && var0 < var4 + var6 && var2 >= var5 && var2 < var5 + var7;
   }

   public void onClose() {
      this.finishTextEditing();
      FlowerPortRuntime.save();
      NotificationManager.INSTANCE.post(NotificationType.SUCCESS, "HUD Editor", "Layout saved");
      super.onClose();
   }

   public boolean isPauseScreen() {
      return false;
   }

   private record CompactAttachment(float x, float y) {
   }

   private record EditorItem(EpsilonHudModule module, List<EpsilonHudModule> members, String label, float x, float y, float width, float height, int color) {
      boolean contains(double var1, double var3) {
         return HudEditorScreen.contains(var1, var3, this.x, this.y, this.width, this.height);
      }
   }

   private record GroupDragOffset(EpsilonHudModule module, float offsetX, float offsetY) {
   }

   private record Slot(Setting<?> setting, float y, float height) {
   }

   private record SnapPoint(float x, float y) {
   }
}
