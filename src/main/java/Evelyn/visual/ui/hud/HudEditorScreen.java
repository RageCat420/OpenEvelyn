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

   public void extractBackground(GuiGraphicsExtractor graphics, int mouseX2, int mouseY2, float delta) {
   }

   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX2, int mouseY2, float delta) {
      this.mouseX = mouseX2;
      this.mouseY = mouseY2;
      if (this.minecraft.player != null) {
         for (EpsilonHudModule epsilonHudModule : this.hudModules()) {
            if (epsilonHudModule instanceof LegacyHudModule legacyHudModule && legacyHudModule.element() != null && epsilonHudModule.isEnabled() && legacyHudModule.element().isElementVisible()) {
               legacyHudModule.element().renderElement(graphics, delta);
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
            target -> target instanceof EpsilonHudModule || target == HudFusionManager.INSTANCE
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
         float moduleListHeight2 = this.moduleListHeight();
         if (MenuThemes.isPrism()) {
            PrismStyle.glass(canvas, 8.0F, 28.0F, 144.0F, moduleListHeight2, 4.0F, this.mouseX, this.mouseY, 0.95F, false);
         } else {
            SkijaUi.rounded(canvas, 8.0F, 28.0F, 144.0F, moduleListHeight2, 3.0F, UiTheme.withAlpha(UiTheme.SURFACE, 225));
         }

         int save2 = canvas.save();

         try {
            canvas.clipRect(Rect.makeXYWH(8.0F, 28.0F, 144.0F, moduleListHeight2));
            List list = this.hudModules();

            for (int index = 0; index < list.size(); index++) {
               EpsilonHudModule epsilonHudModule = (EpsilonHudModule)list.get(index);
               float rowY = 28.0F + index * 18.0F - this.moduleScroll;
               if (!(rowY + 18.0F < 28.0F) && !(rowY >= 28.0F + moduleListHeight2)) {
                  if (epsilonHudModule == this.selectedModule) {
                     SkijaUi.rounded(canvas, 10.0F, rowY + 1.0F, 140.0F, 16.0F, 2.0F, UiTheme.withAlpha(UiTheme.accent(), 55));
                  }

                  SkijaUi.rounded(canvas, 14.0F, rowY + 5.0F, 8.0F, 8.0F, 2.0F, epsilonHudModule.isEnabled() ? UiTheme.accent() : TRACK);
                  SkijaUi.text(
                     canvas,
                     HudRenderUtil.fit(epsilonHudModule.displayName(), 111.0F, 7.5F, false),
                     27.0F,
                     rowY,
                     18.0F,
                     epsilonHudModule.isEnabled() ? UiTheme.TEXT : UiTheme.TEXT_MUTED,
                     7.5F
                  );
               }
            }
         } finally {
            canvas.restoreToCount(save2);
         }
      }
   }

   private boolean clickModuleList(float mouseX, float mouseY, int button) {
      if (contains(
         mouseX, mouseY, 8.0F, 8.0F, 144.0F, 20.0F
      )) {
         if (button == 0) {
            this.modulesOpen = !this.modulesOpen;
         }

         return true;
      } else if (this.modulesOpen
         && contains(mouseX, mouseY, 8.0F, 28.0F, 144.0F, this.moduleListHeight())
         )
       {
         int rowIndex = (int)((mouseY - 28.0F + this.moduleScroll) / 18.0F);
         List list = this.hudModules();
         if (rowIndex >= 0 && rowIndex < list.size()) {
            EpsilonHudModule epsilonHudModule = (EpsilonHudModule)list.get(rowIndex);
            if (button == 0 && mouseX < 25.0F) {
               epsilonHudModule.toggle();
               if (HUD.INSTANCE.componentSetting(epsilonHudModule) != null) {
                  HUD.INSTANCE.captureChildStates();
               }

               if (!epsilonHudModule.isEnabled() && this.selectedModule == epsilonHudModule) {
                  this.selectedModule = null;
               }
            } else if (button == 0 || button == 1) {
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
      long now = System.nanoTime();
      float deltaTime = Math.min(
         0.08F, Math.max(0.0F, (float)(now - this.lastFrameNanos) / 1e+09F)
      );
      this.lastFrameNanos = now;
      if (this.selectedModule == null) {
         this.inspectorProgress = approach(this.inspectorProgress, 0.0F, deltaTime, 14.0F);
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
            float sidebarHeight = 22.0F + this.sidebarBodyHeight(list) + 5.0F;
            float gap = 8.0F;
            float rightX = editorItem2.x() + editorItem2.width() + gap;
            float leftX = editorItem2.x() - 150.0F - gap;
            float sidebarTargetX;
            if (rightX + 150.0F <= this.width - 6.0F) {
               sidebarTargetX = rightX;
            } else if (leftX >= 6.0F) {
               sidebarTargetX = leftX;
            } else {
               sidebarTargetX = HudRenderUtil.clamp(
                  rightX,
                  6.0F,
                  Math.max(6.0F, this.width - 150.0F - 6.0F)
               );
            }

            float sidebarTargetY = HudRenderUtil.clamp(
               editorItem2.y(), 6.0F, Math.max(6.0F, this.height - sidebarHeight - 6.0F)
            );
            if (!Float.isNaN(this.sidebarX) && !Float.isNaN(this.sidebarY)) {
               this.sidebarX = approach(this.sidebarX, sidebarTargetX, deltaTime, 13.0F);
               this.sidebarY = approach(this.sidebarY, sidebarTargetY, deltaTime, 13.0F);
            } else {
               this.sidebarX = sidebarTargetX;
               this.sidebarY = sidebarTargetY;
            }

            this.inspectorProgress = approach(this.inspectorProgress, 1.0F, deltaTime, 14.0F);
            this.clampScroll(list);
         }
      }
   }

   private static float approach(float current, float target, float deltaTime, float speed) {
      float result = current + (target - current) * (1.0F - (float)Math.exp(-speed * deltaTime));
      return Math.abs(target - result) < 0.001F ? target : result;
   }

   private void drawSidebar(Canvas canvas) {
      List<HudEditorScreen.Slot> list = this.buildSlots();
      float bodyHeight = this.sidebarBodyHeight(list);
      float panelHeight = 22.0F + bodyHeight + 5.0F;
      int layerId = canvas.saveLayerAlpha(
         null,
         Math.round(255.0F * HudRenderUtil.clamp(this.inspectorProgress, 0.0F, 1.0F))
      );
      HudRenderUtil.panel(canvas, this.sidebarX, this.sidebarY, 150.0F, panelHeight, 184);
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
      float sidebarY2 = this.sidebarY + 22.0F;
      canvas.save();
      canvas.clipRect(Rect.makeXYWH(this.sidebarX, sidebarY2, 150.0F, bodyHeight));
      float contentStartY = sidebarY2 - this.sidebarScroll;

      for (HudEditorScreen.Slot slot : list) {
         float rowY = contentStartY + slot.y();
         if (!(rowY + slot.height() < sidebarY2) && !(rowY > sidebarY2 + bodyHeight)) {
            this.drawSettingRow(canvas, slot.setting(), rowY, slot.height());
         }
      }

      canvas.restore();
      this.drawScrollbar(canvas, sidebarY2, bodyHeight, contentHeight(list));
      canvas.restoreToCount(layerId);
   }

   private void drawSettingRow(Canvas canvas, Setting<?> setting, float rowY, float rowHeight) {
      boolean hovered = contains(this.mouseX, this.mouseY, this.sidebarX, rowY, 150.0F, rowHeight);
      if (hovered) {
         SkijaUi.rounded(
            canvas,
            this.sidebarX + 4.0F,
            rowY + 1.0F,
            142.0F,
            Math.max(1.0F, rowHeight - 2.0F),
            3.0F,
            UiTheme.withAlpha(UiTheme.SURFACE_HOVER, 120)
         );
      }

      float labelWidth = setting instanceof ColorSetting
         ? 52.0F
         : (setting instanceof StringSetting && !(setting instanceof FontSetting) ? 64.0F : 74.0F);
      SkijaUi.text(
         canvas,
         HudRenderUtil.fit(setting.displayName(), labelWidth, 7.0F, false),
         this.sidebarX + 8.0F,
         rowY,
         13.0F,
         UiTheme.TEXT_MUTED,
         7.0F
      );
      if (setting instanceof BooleanSetting booleanSetting) {
         float sidebarX2 = this.sidebarX + 150.0F - 16.0F;
         SkijaUi.rounded(
            canvas,
            sidebarX2,
            rowY + 3.5F,
            9.0F,
            9.0F,
            2.0F,
            booleanSetting.get() ? UiTheme.accent() : TRACK
         );
      } else if (setting instanceof FontSetting fontSetting) {
         this.drawRight(
            canvas,
            HudRenderUtil.fit(fontSetting.displayValue(), 60.0F, 7.0F, false),
            rowY,
            13.0F,
            UiTheme.accent(),
            7.0F
         );
      } else if (setting instanceof EnumSetting enumSetting) {
         this.drawRight(
            canvas,
            HudRenderUtil.fit(enumSetting.displayValue(), 60.0F, 7.0F, false),
            rowY,
            13.0F,
            UiTheme.accent(),
            7.0F
         );
      } else if (setting instanceof IntSetting intSetting) {
         this.drawRight(canvas, Integer.toString(intSetting.get()), rowY, 12.0F, UiTheme.TEXT, 7.0F);
         this.drawNumberTrack(canvas, rowY, intSetting.fraction());
      } else if (setting instanceof DoubleSetting doubleSetting) {
         this.drawRight(
            canvas,
            trimZeros(String.format(Locale.ROOT, "%.2f", doubleSetting.get())),
            rowY,
            12.0F,
            UiTheme.TEXT,
            7.0F
         );
         this.drawNumberTrack(canvas, rowY, doubleSetting.fraction());
      } else if (setting instanceof ColorSetting colorSetting) {
         this.drawColor(canvas, colorSetting, rowY);
      } else if (setting instanceof StringSetting stringSetting) {
         this.drawStringField(canvas, stringSetting, rowY);
      } else if (setting instanceof ButtonSetting) {
         this.drawRight(canvas, "RUN", rowY, 13.0F, UiTheme.accent(), 7.0F);
      }
   }

   private void drawStringField(Canvas canvas, StringSetting stringSetting, float rowY) {
      boolean editing = this.editingString == stringSetting;
      float sidebarX2 = this.sidebarX + 150.0F - 68.0F;
      float fieldY = rowY + 1.5F;
      float fieldWidth = 61.0F;
      float fieldHeight = 11.0F;
      SkijaUi.rounded(canvas, sidebarX2, fieldY, fieldWidth, fieldHeight, 2.0F, editing ? UiTheme.accent() : TRACK);
      SkijaUi.rounded(
         canvas,
         sidebarX2 + 1.0F,
         fieldY + 1.0F,
         fieldWidth - 2.0F,
         fieldHeight - 2.0F,
         1.5F,
         UiTheme.withAlpha(UiTheme.SURFACE, 238)
      );
      String text3 = editing ? this.editText : stringSetting.get();
      String text2 = text3.isEmpty() && !editing ? "Empty" : text3;
      int textColor = text3.isEmpty() && !editing ? UiTheme.TEXT_FAINT : UiTheme.TEXT;
      float textX = sidebarX2 + 4.0F;
      float clipWidth = fieldWidth - 8.0F;
      float scrollOffset = 0.0F;
      if (editing) {
         int count = Math.max(0, Math.min(this.editCursor, text3.length()));
         scrollOffset = Math.max(
            0.0F, SkijaUi.textWidth(text3.substring(0, count), 7.0F) - clipWidth + 1.0F
         );
      }

      canvas.save();
      canvas.clipRect(Rect.makeXYWH(textX, fieldY, clipWidth, fieldHeight));
      if (editing && this.selectAll && !text3.isEmpty()) {
         SkijaUi.fill(
            canvas,
            textX,
            fieldY + 2.0F,
            Math.min(clipWidth, SkijaUi.textWidth(text3, 7.0F)),
            fieldHeight - 4.0F,
            UiTheme.withAlpha(UiTheme.accent(), 52)
         );
      }

      SkijaUi.text(canvas, text2, textX - scrollOffset, fieldY, fieldHeight, textColor, 7.0F);
      if (editing && System.currentTimeMillis() / 500L % 2L == 0L) {
         float cursorX = textX - scrollOffset + SkijaUi.textWidth(text3.substring(0, this.editCursor), 7.0F);
         SkijaUi.fill(
            canvas, cursorX, fieldY + 2.0F, 1.0F, fieldHeight - 4.0F, UiTheme.accent()
         );
      }

      canvas.restore();
   }

   private void drawNumberTrack(Canvas canvas, float rowY, float fraction) {
      float sidebarX2 = this.sidebarX + 13.0F;
      float trackWidth = 130.0F;
      float trackY = rowY + 18.0F - 4.0F;
      SkijaUi.fill(canvas, sidebarX2, trackY, trackWidth, 2.0F, TRACK);
      SkijaUi.fill(
         canvas,
         sidebarX2,
         trackY,
         trackWidth * HudRenderUtil.clamp(fraction, 0.0F, 1.0F),
         2.0F,
         UiTheme.accent()
      );
   }

   private void drawColor(Canvas canvas, ColorSetting colorSetting, float rowY) {
      Color color = colorSetting.get();
      boolean editing = this.editingColor == colorSetting;
      float sidebarX2 = this.sidebarX + 150.0F - 79.0F;
      float fieldY = rowY + 1.5F;
      float fieldWidth = 58.0F;
      float fieldHeight = 11.0F;
      SkijaUi.rounded(canvas, sidebarX2, fieldY, fieldWidth, fieldHeight, 2.0F, editing ? UiTheme.accent() : TRACK);
      SkijaUi.rounded(
         canvas,
         sidebarX2 + 1.0F,
         fieldY + 1.0F,
         fieldWidth - 2.0F,
         fieldHeight - 2.0F,
         1.5F,
         UiTheme.withAlpha(UiTheme.SURFACE, 238)
      );
      String text3 = editing ? this.editText : colorSetting.hex();
      float textX = sidebarX2 + 3.0F;
      float clipWidth = fieldWidth - 6.0F;
      float scrollOffset = 0.0F;
      if (editing) {
         int count = Math.max(0, Math.min(this.editCursor, text3.length()));
         scrollOffset = Math.max(
            0.0F, SkijaUi.textWidth(text3.substring(0, count), 7.0F) - clipWidth + 1.0F
         );
      }

      canvas.save();
      canvas.clipRect(Rect.makeXYWH(textX, fieldY, clipWidth, fieldHeight));
      if (editing && this.selectAll && !text3.isEmpty()) {
         SkijaUi.fill(
            canvas,
            textX,
            fieldY + 2.0F,
            Math.min(clipWidth, SkijaUi.textWidth(text3, 7.0F)),
            fieldHeight - 4.0F,
            UiTheme.withAlpha(UiTheme.accent(), 52)
         );
      }

      SkijaUi.text(canvas, text3, textX - scrollOffset, fieldY, fieldHeight, editing ? UiTheme.TEXT : UiTheme.TEXT_MUTED, 7.0F);
      if (editing && System.currentTimeMillis() / 500L % 2L == 0L) {
         float cursorX = textX - scrollOffset + SkijaUi.textWidth(text3.substring(0, this.editCursor), 7.0F);
         SkijaUi.fill(
            canvas, cursorX, fieldY + 2.0F, 1.0F, fieldHeight - 4.0F, UiTheme.accent()
         );
      }

      canvas.restore();
      SkijaUi.rounded(
         canvas,
         this.sidebarX + 150.0F - 18.0F,
         rowY + 3.0F,
         11.0F,
         8.0F,
         2.0F,
         colorSetting.argb()
      );
      int[] array = new int[]{color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha()};
      int channelCount = colorSetting.allowAlpha() ? 4 : 3;

      for (int index = 0; index < channelCount; index++) {
         float channelY = rowY + 13.0F + index * 9.0F;
         SkijaUi.boldText(
            canvas,
            CHANNEL_LABELS[index],
            this.sidebarX + 13.0F,
            channelY,
            9.0F,
            CHANNEL_COLORS[index],
            7.0F
         );
         float sidebarX3 = this.sidebarX + 22.0F;
         float trackWidth = 98.0F;
         SkijaUi.fill(canvas, sidebarX3, channelY + 3.5F, trackWidth, 2.0F, TRACK);
         SkijaUi.fill(
            canvas,
            sidebarX3,
            channelY + 3.5F,
            trackWidth * array[index] / 255.0F,
            2.0F,
            CHANNEL_COLORS[index]
         );
         String text2 = Integer.toString(array[index]);
         float numberWidth = SkijaUi.textWidth(text2, 7.0F);
         SkijaUi.text(
            canvas,
            text2,
            this.sidebarX + 150.0F - 7.0F - numberWidth,
            channelY,
            9.0F,
            UiTheme.TEXT_MUTED,
            7.0F
         );
      }
   }

   private void drawRight(Canvas canvas, String text2, float y, float height, int color, float fontSize) {
      float labelWidth = SkijaUi.textWidth(text2, fontSize);
      SkijaUi.text(canvas, text2, this.sidebarX + 150.0F - 8.0F - labelWidth, y, height, color, fontSize);
   }

   private void drawScrollbar(Canvas canvas, float topY, float viewportHeight, float totalHeight) {
      if (!(totalHeight <= viewportHeight) && !(viewportHeight <= 0.0F)) {
         float thumbHeight = Math.max(12.0F, viewportHeight * viewportHeight / totalHeight);
         float trackHeight = viewportHeight - thumbHeight;
         float maxScroll = totalHeight - viewportHeight;
         float thumbY = topY + (maxScroll <= 0.0F ? 0.0F : this.sidebarScroll / maxScroll * trackHeight);
         SkijaUi.fill(
            canvas,
            this.sidebarX + 150.0F - 2.5F,
            topY,
            2.0F,
            viewportHeight,
            UiTheme.withAlpha(UiTheme.BORDER, 120)
         );
         SkijaUi.fill(
            canvas,
            this.sidebarX + 150.0F - 2.5F,
            thumbY,
            2.0F,
            thumbHeight,
            UiTheme.accent()
         );
      }
   }

   private void drawItem(Canvas canvas, HudEditorScreen.EditorItem editorItem, boolean selected) {
      boolean contains2 = editorItem.contains(this.mouseX, this.mouseY);
      int color2 = !selected && !contains2 ? UiTheme.withAlpha(editorItem.color(), 176) : editorItem.color();
      drawOutline(
         canvas,
         editorItem.x() - 1.0F,
         editorItem.y() - 1.0F,
         editorItem.width() + 2.0F,
         editorItem.height() + 2.0F,
         color2
      );
      this.drawItemLabel(canvas, editorItem, color2, selected);
   }

   private void drawItemLabel(Canvas canvas, HudEditorScreen.EditorItem editorItem, int outlineColor, boolean selected) {
      String text = HudRenderUtil.fit(editorItem.label(), 92.0F, 6.4F, true);
      float labelWidth = Math.max(18.0F, SkijaUi.boldTextWidth(text, 6.4F) + 7.0F);
      float labelX = HudRenderUtil.clamp(editorItem.x(), 0.0F, Math.max(0.0F, this.width - labelWidth));
      float labelY;
      if (editorItem.y() >= 13.0F) {
         labelY = editorItem.y() - 11.0F - 2.0F;
      } else if (editorItem.y() + editorItem.height() + 11.0F + 2.0F <= this.height) {
         labelY = editorItem.y() + editorItem.height() + 2.0F;
      } else if (editorItem.x() + editorItem.width() + labelWidth + 2.0F <= this.width) {
         labelX = editorItem.x() + editorItem.width() + 2.0F;
         labelY = HudRenderUtil.clamp(editorItem.y(), 0.0F, Math.max(0.0F, this.height - 11.0F));
      } else if (editorItem.x() >= labelWidth + 2.0F) {
         labelX = editorItem.x() - labelWidth - 2.0F;
         labelY = HudRenderUtil.clamp(editorItem.y(), 0.0F, Math.max(0.0F, this.height - 11.0F));
      } else {
         labelY = HudRenderUtil.clamp(editorItem.y(), 0.0F, Math.max(0.0F, this.height - 11.0F));
      }

      SkijaUi.fill(canvas, labelX, labelY, labelWidth, 11.0F, UiTheme.withAlpha(UiTheme.SURFACE, selected ? 218 : 184));
      drawOutline(canvas, labelX, labelY, labelWidth, 11.0F, outlineColor);
      SkijaUi.boldText(
         canvas, text, labelX + 3.5F, labelY, 11.0F, UiTheme.TEXT, 6.4F
      );
   }

   private static void drawOutline(Canvas canvas, float x, float y, float width, float height, int color) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         SkijaUi.fill(canvas, x, y, width, 1.0F, color);
         SkijaUi.fill(
            canvas, x, y + Math.max(0.0F, height - 1.0F), width, 1.0F, color
         );
         if (height > 2.0F) {
            SkijaUi.fill(canvas, x, y + 1.0F, 1.0F, height - 2.0F, color);
            SkijaUi.fill(
               canvas,
               x + Math.max(0.0F, width - 1.0F),
               y + 1.0F,
               1.0F,
               height - 2.0F,
               color
            );
         }
      }
   }

   private void drawActions(Canvas canvas) {
      float width2 = this.width - 8.0F - 54.0F;
      float resetX = width2 - 5.0F - 54.0F;
      float height2 = this.height - 8.0F - 20.0F;
      this.drawButton(
         canvas, resetX, height2, "RESET", false, contains(this.mouseX, this.mouseY, resetX, height2, 54.0F, 20.0F)
      );
      this.drawButton(
         canvas, width2, height2, "DONE", true, contains(this.mouseX, this.mouseY, width2, height2, 54.0F, 20.0F)
      );
   }

   private void drawButton(Canvas canvas, float x, float y, String text, boolean primary, boolean hovered) {
      int borderColor = primary ? UiTheme.accent() : UiTheme.withAlpha(UiTheme.BORDER, 210);
      int fillColor = hovered ? UiTheme.withAlpha(UiTheme.CONTROL_HOVER, 218) : UiTheme.withAlpha(UiTheme.SURFACE, 184);
      SkijaUi.rounded(canvas, x, y, 54.0F, 20.0F, 3.0F, borderColor);
      SkijaUi.rounded(
         canvas,
         x + 1.0F,
         y + 1.0F,
         52.0F,
         18.0F,
         2.0F,
         fillColor
      );
      float labelWidth = SkijaUi.boldTextWidth(text, 6.8F);
      SkijaUi.boldText(
         canvas,
         text,
         x + (54.0F - labelWidth) * 0.5F,
         y,
         20.0F,
         primary ? UiTheme.TEXT : UiTheme.TEXT_MUTED,
         6.8F
      );
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      float mouseX = (float)event.x();
      float mouseY = (float)event.y();
      this.finishTextEditing();
      if (this.clickModuleList(mouseX, mouseY, event.button())) {
         return true;
      }

      if (this.clickSidebar(mouseX, mouseY, event.button())) {
         return true;
      }

      float width2 = this.width - 8.0F - 54.0F;
      float resetX = width2 - 5.0F - 54.0F;
      float height2 = this.height - 8.0F - 20.0F;
      if (contains(mouseX, mouseY, width2, height2, 54.0F, 20.0F)) {
         if (event.button() == 0) {
            this.onClose();
         }

         return true;
      } else if (contains(mouseX, mouseY, resetX, height2, 54.0F, 20.0F)) {
         if (event.button() == 0) {
            this.resetPositions();
         }

         return true;
      } else {
         List list = this.items();

         for (int index = list.size() - 1; index >= 0; index--) {
            HudEditorScreen.EditorItem editorItem = (HudEditorScreen.EditorItem)list.get(index);
            if (editorItem.contains(mouseX, mouseY)) {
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
                  this.dragOffsetX = mouseX - editorItem.x();
                  this.dragOffsetY = mouseY - editorItem.y();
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

         return super.mouseClicked(event, doubleClick);
      }
   }

   private void selectModule(EpsilonHudModule epsilonHudModule) {
      if (this.selectedModule != epsilonHudModule) {
         this.finishTextEditing();
         boolean noPreviousSelection = this.selectedModule == null;
         this.selectedModule = epsilonHudModule;
         this.sidebarScroll = 0.0F;
         this.draggingNumber = null;
         this.draggingColor = null;
         this.draggingColorChannel = -1;
         this.inspectorProgress = noPreviousSelection ? 0.0F : Math.min(this.inspectorProgress, 0.72F);
      }
   }

   private boolean clickSidebar(float mouseX, float mouseY, int button) {
      List<HudEditorScreen.Slot> list = this.buildSlots();
      float bodyHeight = this.sidebarBodyHeight(list);
      float panelHeight = 22.0F + bodyHeight + 5.0F;
      if (!contains(mouseX, mouseY, this.sidebarX, this.sidebarY, 150.0F, panelHeight)) {
         return false;
      }

      float sidebarY2 = this.sidebarY + 22.0F;
      if (mouseY < sidebarY2) {
         return true;
      }

      if (mouseY >= sidebarY2 + bodyHeight) {
         return true;
      }

      float contentY = mouseY - sidebarY2 + this.sidebarScroll;

      for (HudEditorScreen.Slot slot : list) {
         if (!(contentY < slot.y()) && !(contentY >= slot.y() + slot.height())) {
            float rowY = contentY - slot.y();
            this.clickSetting(slot.setting(), mouseX, rowY, button);
            this.clampScroll(list);
            return true;
         }
      }

      return true;
   }

   private void clickSetting(Setting<?> setting, float mouseX, float localY, int button) {
      if (setting instanceof BooleanSetting booleanSetting) {
         if (button == 0 || button == 1) {
            booleanSetting.toggle();
         }
      } else if (setting instanceof FontSetting fontSetting) {
         fontSetting.cycle(button == 1 ? -1 : 1);
      } else if (setting instanceof EnumSetting enumSetting) {
         enumSetting.cycle(button == 1 ? -1 : 1);
      } else if (setting instanceof IntSetting intSetting) {
         if (button == 1) {
            intSetting.set(intSetting.get() - intSetting.step());
         } else if (button == 0) {
            this.beginNumberDrag(setting, this.sidebarX + 13.0F, 130.0F, mouseX);
         }
      } else if (setting instanceof DoubleSetting doubleSetting) {
         if (button == 1) {
            doubleSetting.set(doubleSetting.get() - doubleSetting.step());
         } else if (button == 0) {
            this.beginNumberDrag(setting, this.sidebarX + 13.0F, 130.0F, mouseX);
         }
      } else if (setting instanceof ColorSetting colorSetting) {
         if (button == 1) {
            colorSetting.reset();
         } else if (button == 0
            && localY < 13.0F
            && mouseX >= this.sidebarX + 150.0F - 79.0F
            && mouseX < this.sidebarX + 150.0F - 21.0F) {
            this.focusColor(colorSetting);
         } else if (button == 0 && localY >= 13.0F) {
            int channelIndex = (int)((localY - 13.0F) / 9.0F);
            int channelCount = colorSetting.allowAlpha() ? 4 : 3;
            if (channelIndex >= 0 && channelIndex < channelCount) {
               this.draggingColor = colorSetting;
               this.draggingColorChannel = channelIndex;
               this.draggingTrackX = this.sidebarX + 22.0F;
               this.draggingTrackWidth = 98.0F;
               this.updateColor(mouseX);
            }
         }
      } else if (setting instanceof StringSetting stringSetting) {
         if (button == 1) {
            stringSetting.reset();
         } else if (button == 0) {
            this.editingString = stringSetting;
            this.editingColor = null;
            this.colorBeforeEdit = null;
            this.editText = stringSetting.get();
            this.editCursor = this.editText.length();
            this.selectAll = false;
         }
      } else if (setting instanceof ButtonSetting buttonSetting && button == 0) {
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
               int previousIndex2 = previousIndex(this.editText, this.editCursor);
               this.editText = this.editText.substring(0, previousIndex2) + this.editText.substring(this.editCursor);
               this.editCursor = previousIndex2;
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
               int nextIndex2 = nextIndex(this.editText, this.editCursor);
               this.editText = this.editText.substring(0, this.editCursor) + this.editText.substring(nextIndex2);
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

         int editingColor2 = this.editingColor != null ? 9 : 64;
         int count = editingColor2 - this.editText.length();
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

   private static int previousIndex(String text, int cursor) {
      return cursor <= 0 ? 0 : text.offsetByCodePoints(cursor, -1);
   }

   private static int nextIndex(String text, int cursor) {
      return cursor >= text.length() ? text.length() : text.offsetByCodePoints(cursor, 1);
   }

   private void beginNumberDrag(Setting<?> setting, float trackX, float trackWidth, float mouseX) {
      this.draggingNumber = setting;
      this.draggingTrackX = trackX;
      this.draggingTrackWidth = trackWidth;
      this.updateNumber(mouseX);
   }

   private void updateNumber(float mouseX) {
      float fraction = HudRenderUtil.clamp((mouseX - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F);
      if (this.draggingNumber instanceof IntSetting intSetting) {
         double stepOffset = Math.round((intSetting.max() - intSetting.min()) * fraction / intSetting.step());
         intSetting.set((int)Math.round(intSetting.min() + stepOffset * intSetting.step()));
      } else if (this.draggingNumber instanceof DoubleSetting doubleSetting) {
         double rawValue = doubleSetting.min() + (doubleSetting.max() - doubleSetting.min()) * fraction;
         double roundedSteps = Math.round((rawValue - doubleSetting.min()) / doubleSetting.step());
         doubleSetting.set(doubleSetting.min() + roundedSteps * doubleSetting.step());
      }
   }

   private void updateColor(float mouseX) {
      if (this.draggingColor != null && this.draggingColorChannel >= 0) {
         int channelValue = Math.round(
            HudRenderUtil.clamp((mouseX - this.draggingTrackX) / this.draggingTrackWidth, 0.0F, 1.0F)
               * 255.0F
         );
         Color color = this.draggingColor.get();
         int red = this.draggingColorChannel == 0 ? channelValue : color.getRed();
         int green = this.draggingColorChannel == 1 ? channelValue : color.getGreen();
         int blue = this.draggingColorChannel == 2 ? channelValue : color.getBlue();
         int alpha = this.draggingColorChannel == 3 ? channelValue : color.getAlpha();
         this.draggingColor.set(new Color(red, green, blue, alpha));
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
      if (this.draggingNumber != null) {
         this.updateNumber((float)event.x());
         return true;
      }

      if (this.draggingColor != null) {
         this.updateColor((float)event.x());
         return true;
      }

      if (this.dragging == null) {
         return super.mouseDragged(event, deltaX, deltaY);
      }

      float newX = (float)event.x() - this.dragOffsetX;
      float newY = (float)event.y() - this.dragOffsetY;
      HudEditorScreen.SnapPoint snapPoint = this.snapPosition(this.dragging, newX, newY);

      for (HudEditorScreen.GroupDragOffset groupDragOffset : this.draggingMembers) {
         groupDragOffset.module().moveTo(snapPoint.x() + groupDragOffset.offsetX(), snapPoint.y() + groupDragOffset.offsetY(), this.width, this.height);
      }

      if (this.dragging.module() instanceof Notifications notifications) {
         notifications.useCustomPosition();
      }

      return true;
   }

   private HudEditorScreen.SnapPoint snapPosition(HudEditorScreen.EditorItem editorItem2, float targetX, float targetY) {
      float snapThreshold = 7.0F;
      float snappedX = targetX;
      float snappedY = targetY;
      float bestXDistance = snapThreshold + 1.0F;
      float bestYDistance = snapThreshold + 1.0F;

      for (HudEditorScreen.EditorItem editorItem : this.items()) {
         if (!editorItem2.members().contains(editorItem.module())) {
            if (rangesOverlap(targetY, editorItem2.height(), editorItem.y(), editorItem.height())) {
               float[] array = new float[]{editorItem.x() + editorItem.width(), editorItem.x() - editorItem2.width()};

               for (int index = 0; index < array.length; index++) {
                  float edgeXDistance = Math.abs(targetX - array[index]);
                  if (edgeXDistance <= snapThreshold && edgeXDistance < bestXDistance) {
                     HudEditorScreen.CompactAttachment compactAttachment2 = this.compactAttachment(editorItem2, editorItem, index == 0);
                     snappedX = compactAttachment2 == null ? array[index] : compactAttachment2.x();
                     bestXDistance = edgeXDistance;
                     if (compactAttachment2 != null) {
                        snappedY = compactAttachment2.y();
                        bestYDistance = 0.0F;
                     }
                  }
               }
            }

            float[] array2 = new float[]{
               editorItem.x(), editorItem.x() + (editorItem.width() - editorItem2.width()) * 0.5F, editorItem.x() + editorItem.width() - editorItem2.width()
            };

            for (float alignCandidateX : array2) {
               float alignXDistance = Math.abs(targetX - alignCandidateX);
               if (alignXDistance <= snapThreshold && alignXDistance < bestXDistance) {
                  snappedX = alignCandidateX;
                  bestXDistance = alignXDistance;
               }
            }

            if (rangesOverlap(targetX, editorItem2.width(), editorItem.x(), editorItem.width())) {
               float[] array4 = new float[]{editorItem.y() + editorItem.height(), editorItem.y() - editorItem2.height()};

               for (float edgeCandidateY : array4) {
                  float edgeYDistance = Math.abs(targetY - edgeCandidateY);
                  if (edgeYDistance <= snapThreshold && edgeYDistance < bestYDistance) {
                     snappedY = edgeCandidateY;
                     bestYDistance = edgeYDistance;
                  }
               }
            }

            float[] array3 = new float[]{
               editorItem.y(), editorItem.y() + (editorItem.height() - editorItem2.height()) * 0.5F, editorItem.y() + editorItem.height() - editorItem2.height()
            };

            for (float alignCandidateY : array3) {
               float alignYDistance = Math.abs(targetY - alignCandidateY);
               if (alignYDistance <= snapThreshold && alignYDistance < bestYDistance) {
                  snappedY = alignCandidateY;
                  bestYDistance = alignYDistance;
               }
            }
         }
      }

      return new HudEditorScreen.SnapPoint(snappedX, snappedY);
   }

   private HudEditorScreen.CompactAttachment compactAttachment(HudEditorScreen.EditorItem editorItem2, HudEditorScreen.EditorItem editorItem, boolean toRight) {
      if (editorItem2.members().size() == 1
         && HudFusionManager.compactReadout(editorItem2.module())
         && !editorItem.members().stream().anyMatch(epsilonHudModule2 -> !HudFusionManager.compactReadout(epsilonHudModule2))) {
         EpsilonHudModule epsilonHudModule = this.edgeMember(editorItem, toRight);
         float attachX = toRight ? epsilonHudModule.hudX(this.width) + epsilonHudModule.hudWidth(this.width) : epsilonHudModule.hudX(this.width) - editorItem2.module().hudWidth(this.width);
         return new HudEditorScreen.CompactAttachment(attachX, epsilonHudModule.hudY(this.height));
      } else {
         return null;
      }
   }

   private EpsilonHudModule edgeMember(HudEditorScreen.EditorItem editorItem, boolean pickRight) {
      if (editorItem.members().size() == 1) {
         return editorItem.module();
      }

      HudFusionManager.FusionSelection fusionSelection = HudFusionManager.selection(editorItem.module(), this.width, this.height);
      EpsilonHudModule epsilonHudModule2 = editorItem.members().getFirst();
      float left = pickRight ? fusionSelection.cellBounds(epsilonHudModule2).getRight() : fusionSelection.cellBounds(epsilonHudModule2).getLeft();

      for (int index = 1; index < editorItem.members().size(); index++) {
         EpsilonHudModule epsilonHudModule = editorItem.members().get(index);
         Rect rect = fusionSelection.cellBounds(epsilonHudModule);
         float left2 = pickRight ? rect.getRight() : rect.getLeft();
         if (pickRight && left2 > left || !pickRight && left2 < left) {
            epsilonHudModule2 = epsilonHudModule;
            left = left2;
         }
      }

      return epsilonHudModule2;
   }

   private void detachGroup(HudEditorScreen.EditorItem editorItem) {
      ArrayList<EpsilonHudModule> list = new ArrayList<>(editorItem.members());
      HudFusionManager.FusionSelection fusionSelection = HudFusionManager.selection(editorItem.module(), this.width, this.height);
      list.sort((firstModule, secondModule) -> Float.compare(fusionSelection.cellBounds(firstModule).getLeft(), fusionSelection.cellBounds(secondModule).getLeft()));
      float count = 10.0F * Math.max(0, list.size() - 1);

      for (EpsilonHudModule epsilonHudModule2 : list) {
         count += epsilonHudModule2.hudWidth(this.width);
      }

      float startX = HudRenderUtil.clamp(
         editorItem.x(), 6.0F, Math.max(6.0F, this.width - count - 6.0F)
      );
      float startY = HudRenderUtil.clamp(
         editorItem.y(), 6.0F, Math.max(6.0F, this.height - editorItem.height() - 6.0F)
      );
      float cursorX = startX;

      for (EpsilonHudModule epsilonHudModule : list) {
         epsilonHudModule.moveTo(cursorX, startY, this.width, this.height);
         cursorX += epsilonHudModule.hudWidth(this.width) + 10.0F;
      }
   }

   private static boolean rangesOverlap(float startA, float lengthA, float startB, float lengthB) {
      return startA < startB + lengthB && startA + lengthA > startB;
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      boolean present = this.dragging != null || this.draggingNumber != null || this.draggingColor != null;
      this.dragging = null;
      this.draggingMembers = List.of();
      this.draggingNumber = null;
      this.draggingColor = null;
      this.draggingColorChannel = -1;
      return present || super.mouseReleased(event);
   }

   public boolean mouseScrolled(double mouseX2, double mouseY2, double horizontalAmount, double verticalAmount) {
      if (this.modulesOpen
         && contains(mouseX2, mouseY2, 8.0F, 28.0F, 144.0F, this.moduleListHeight())
         )
       {
         this.moduleScroll = HudRenderUtil.clamp(
            this.moduleScroll - (float)verticalAmount * 18.0F,
            0.0F,
            Math.max(0.0F, this.hudModules().size() * 18.0F - this.moduleListHeight())
         );
         return true;
      } else {
         List list = this.buildSlots();
         float bodyHeight = this.sidebarBodyHeight(list);
         if (contains(mouseX2, mouseY2, this.sidebarX, this.sidebarY + 22.0F, 150.0F, bodyHeight)) {
            this.sidebarScroll = this.sidebarScroll - (float)verticalAmount * 20.0F;
            this.clampScroll(list);
            return true;
         } else {
            return super.mouseScrolled(mouseX2, mouseY2, horizontalAmount, verticalAmount);
         }
      }
   }

   private List<HudEditorScreen.Slot> buildSlots() {
      ArrayList<HudEditorScreen.Slot> list = new ArrayList<>();
      if (this.selectedModule == null) {
         return list;
      }

      float offsetY = 0.0F;

      for (Setting setting : this.selectedModule.settings()) {
         if (!this.isHudPosition(this.selectedModule, setting) && setting.visible()) {
            float settingHeight2 = settingHeight(setting);
            list.add(new HudEditorScreen.Slot(setting, offsetY, settingHeight2));
            offsetY += settingHeight2;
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
      float contentHeight2 = contentHeight(list);
      float availableHeight = Math.max(
         0.0F, this.height - 22.0F - 5.0F - 12.0F
      );
      return Math.min(contentHeight2, Math.min(280.0F, availableHeight));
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
      float maxScroll = Math.max(0.0F, contentHeight(list) - this.sidebarBodyHeight(list));
      this.sidebarScroll = HudRenderUtil.clamp(this.sidebarScroll, 0.0F, maxScroll);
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
                  .reduce((text, memberLabel) -> text + " + " + memberLabel)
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
               float moduleWidth = epsilonHudModule.hudWidth(this.width);
               float moduleHeight = epsilonHudModule.hudHeight(this.height);
               float moduleX = epsilonHudModule.hudX(this.width);
               float moduleY = epsilonHudModule.hudY(this.height);
               if (epsilonHudModule instanceof Notifications notifications && !notifications.position.is(Notifications.Position.CUSTOM)) {
                  moduleX = switch ((Notifications.Position)notifications.position.get()) {
                     case TOP_CENTER -> (this.width - moduleWidth) * 0.5F;
                     case TOP_LEFT, BOTTOM_LEFT -> 6.0F;
                     case TOP_RIGHT, BOTTOM_RIGHT -> this.width - moduleWidth - 6.0F;
                     case CUSTOM -> moduleX;
                  };

                  moduleY = switch ((Notifications.Position)notifications.position.get()) {
                     case TOP_CENTER, TOP_LEFT, TOP_RIGHT -> 6.0F;
                     case BOTTOM_LEFT, BOTTOM_RIGHT -> this.height - moduleHeight - 6.0F;
                     case CUSTOM -> moduleY;
                  };
               }

               list.add(new HudEditorScreen.EditorItem(epsilonHudModule, List.of(epsilonHudModule), compactLabel(epsilonHudModule), moduleX, moduleY, moduleWidth, moduleHeight, epsilonHudModule.editorColor()));
            }
         }
      }

      if (this.selectedModule != null) {
         list.sort(Comparator.comparing(item -> item.members().contains(this.selectedModule)));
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

   private static boolean contains(double pointX, double pointY, float rectX, float rectY, float rectWidth, float rectHeight) {
      return pointX >= rectX && pointX < rectX + rectWidth && pointY >= rectY && pointY < rectY + rectHeight;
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
      boolean contains(double pointX, double pointY) {
         return HudEditorScreen.contains(pointX, pointY, this.x, this.y, this.width, this.height);
      }
   }

   private record GroupDragOffset(EpsilonHudModule module, float offsetX, float offsetY) {
   }

   private record Slot(Setting<?> setting, float y, float height) {
   }

   private record SnapPoint(float x, float y) {
   }
}
