package Evelyn.visual.ui.hud;

import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.module.Module;
import Evelyn.visual.module.ModuleManager;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.util.client.InputBind;
import Evelyn.visual.util.client.KeybindUtils;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

public final class KeybindOverlayHUD extends EpsilonHudModule {
   public static final KeybindOverlayHUD INSTANCE = new KeybindOverlayHUD();
   private static final float BASE_WIDTH = 132.0F;
   private static final float HEADER_HEIGHT = 19.0F;
   private static final float ROW_HEIGHT = 13.0F;
   private static final float PADDING = 6.0F;
   private static final float VERTICAL_PADDING = 3.5F;
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.65,
         1.8,
         0.05
      )
   );
   public final BooleanSetting background = this.add(new BooleanSetting("Background", true));
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(UiTheme.withAlpha(UiTheme.SURFACE, 224), true), true).visibleWhen(this.background::get)
   );
   public final BooleanSetting blur = this.add(new BooleanSetting("Blur", false));
   public final IntSetting blurStrength = this.add(new IntSetting("Blur Strength", 6, 1, 16, 1).visibleWhen(this.blur::get));
   public final BooleanSetting border = this.add(new BooleanSetting("Border", true));
   public final DoubleSetting borderWidth = this.add(
      new DoubleSetting(
            "Border Width",
            1.2,
            0.5,
            4.0,
            0.1
         )
         .visibleWhen(this.border::get)
   );
   public final DoubleSetting borderRadius = this.add(
      new DoubleSetting(
            "Border Radius",
            5.0,
            0.0,
            14.0,
            0.5
         )
         .visibleWhen(() -> this.background.get() || this.border.get() || this.blur.get())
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
   public final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", false));
   public final IntSetting shadowStrength = this.add(new IntSetting("Shadow Strength", 10, 2, 24, 1).visibleWhen(this.shadow::get));
   private final Map<Module, KeybindOverlayHUD.RowAnimation> rowAnimations = new IdentityHashMap<>();
   private long lastFrameNanos = System.nanoTime();

   private KeybindOverlayHUD() {
      super("Keybind Overlay", 18, 330, 132.0F, 32.0F);
   }

   @Override
   protected void renderHud(Render2DEvent event) {
      List<KeybindOverlayHUD.BoundModule> list = boundModules();
      float frameDelta2 = this.frameDelta();
      this.updateAnimations(list, frameDelta2);
      float scaleValue = this.scale.get().floatValue();
      float rowHeight = 13.0F * scaleValue;
      float headerHeight = 19.0F * scaleValue;
      float verticalPadding = 3.5F * scaleValue;
      int maxVisibleRows = Math.max(1, (int)((event.height() - headerHeight - verticalPadding * 2.0F - 12.0F) / rowHeight));
      if (list.size() > maxVisibleRows) {
         list = list.subList(0, maxVisibleRows);
      }

      float nameFontSize = 7.2F * scaleValue;
      float bindFontSize = 6.8F * scaleValue;
      float panelWidth = 132.0F * scaleValue;

      for (KeybindOverlayHUD.BoundModule boundModule : list) {
         panelWidth = Math.max(panelWidth, 18.0F * scaleValue + SkijaUi.textWidth(boundModule.name(), nameFontSize) + SkijaUi.textWidth(boundModule.bind(), bindFontSize));
      }

      panelWidth = Math.min(panelWidth, Math.max(4.0F, event.width() - 12.0F));
      float count = verticalPadding * 2.0F + headerHeight + Math.max(1, list.size()) * rowHeight;
      float panelX = this.renderX(event, panelWidth);
      float panelY = this.renderY(event, count);
      float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, count * 0.5F);
      this.updateBounds(panelWidth, count);
      if (!HudFusionManager.isFused(this, event)) {
         if (this.blur.get()) {
            HudRenderUtil.blur(event.canvas(), panelX, panelY, panelWidth, count, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
         }

         if (this.shadow.get()) {
            SkijaUi.dropShadowRounded(
               event.canvas(),
               panelX,
               panelY,
               panelWidth,
               count,
               borderRadiusValue,
               2.0F * scaleValue,
               this.shadowStrength.get().intValue() * scaleValue,
               -1677721600
            );
         }

         if (this.background.get()) {
            HudRenderUtil.coloredSurface(event.canvas(), panelX, panelY, panelWidth, count, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
         }

         if (this.border.get()) {
            HudRenderUtil.border(
               event.canvas(),
               panelX,
               panelY,
               panelWidth,
               count,
               borderRadiusValue,
               this.borderWidth.get().floatValue() * scaleValue,
               1.0F,
               this.borderMode.get(),
               this.borderColor.argb(),
               this.borderStart.argb(),
               this.borderEnd.argb(),
               255
            );
         }
      }

      float contentY = panelY + verticalPadding;
      SkijaUi.boldText(
         event.canvas(), "KEYBINDS", panelX + 6.0F * scaleValue, contentY, headerHeight, UiTheme.TEXT, 7.4F * scaleValue
      );
      SkijaUi.fill(
         event.canvas(),
         panelX + 6.0F * scaleValue,
         contentY + headerHeight - 1.0F * scaleValue,
         panelWidth - 12.0F * scaleValue,
         1.0F * scaleValue,
         UiTheme.withAlpha(UiTheme.accent(), 150)
      );
      if (list.isEmpty()) {
         SkijaUi.text(event.canvas(), "No keybinds", panelX + 6.0F * scaleValue, contentY + headerHeight, rowHeight, UiTheme.TEXT_FAINT, bindFontSize);
      } else {
         float availableWidth = panelWidth - 12.0F * scaleValue;

         for (int index = 0; index < list.size(); index++) {
            KeybindOverlayHUD.BoundModule boundModule2 = (KeybindOverlayHUD.BoundModule)list.get(index);
            float smooth2 = smooth(this.rowAnimations.get(boundModule2.module()).progress);
            float rowY = contentY + headerHeight + index * rowHeight;
            float bindWidth = SkijaUi.textWidth(boundModule2.bind(), bindFontSize);
            String text2 = HudRenderUtil.fit(
               boundModule2.name(), Math.max(8.0F, availableWidth - bindWidth - 8.0F * scaleValue), nameFontSize, false
            );
            int mix2 = mix(UiTheme.TEXT_MUTED, UiTheme.TEXT, smooth2);
            int mix3 = mix(UiTheme.TEXT_FAINT, UiTheme.accent(), smooth2);
            float nameX = panelX
               + 6.0F * scaleValue
               + (1.0F - smooth2) * 1.5F * scaleValue;
            SkijaUi.text(event.canvas(), text2, nameX, rowY, rowHeight, mix2, nameFontSize);
            SkijaUi.text(event.canvas(), boundModule2.bind(), panelX + panelWidth - 6.0F * scaleValue - bindWidth, rowY, rowHeight, mix3, bindFontSize);
         }
      }
   }

   private static List<KeybindOverlayHUD.BoundModule> boundModules() {
      ArrayList list = new ArrayList();

      for (Module module : ModuleManager.INSTANCE.modules()) {
         if (!module.bind().isUnbound()) {
            list.add(new KeybindOverlayHUD.BoundModule(module, module.displayName(), keyText(module.bind())));
         }
      }

      list.sort(Comparator.comparing(KeybindOverlayHUD.BoundModule::name, String.CASE_INSENSITIVE_ORDER));
      return list;
   }

   private void updateAnimations(List<KeybindOverlayHUD.BoundModule> list, float deltaTime) {
      this.rowAnimations.keySet().removeIf(module2 -> module2.bind().isUnbound());

      for (KeybindOverlayHUD.BoundModule boundModule : list) {
         boolean enabled = boundModule.module().isEnabled();
         KeybindOverlayHUD.RowAnimation rowAnimation = this.rowAnimations
            .computeIfAbsent(boundModule.module(), animatedModule -> new KeybindOverlayHUD.RowAnimation(enabled ? 1.0F : 0.0F));
         float targetProgress = enabled ? 1.0F : 0.0F;
         rowAnimation.progress = rowAnimation.progress
            + (targetProgress - rowAnimation.progress) * (1.0F - (float)Math.exp(-12.0F * deltaTime));
         if (Math.abs(targetProgress - rowAnimation.progress) < 0.001F) {
            rowAnimation.progress = targetProgress;
         }
      }
   }

   private float frameDelta() {
      long now = System.nanoTime();
      float deltaSeconds = Math.min(
         0.1F, Math.max(0.0F, (float)(now - this.lastFrameNanos) / 1e+09F)
      );
      this.lastFrameNanos = now;
      return deltaSeconds;
   }

   private static String keyText(InputBind inputBind) {
      StringBuilder builder = new StringBuilder();

      for (InputBind.Modifier modifier : inputBind.modifiers()) {
         if (!builder.isEmpty()) {
            builder.append(" + ");
         }

         builder.append(modifier.displayName());
      }

      if (!builder.isEmpty()) {
         builder.append(" + ");
      }

      return builder.append(KeybindUtils.format(inputBind.keyBind())).toString();
   }

   private static float smooth(float progress) {
      float clamped = Math.max(0.0F, Math.min(1.0F, progress));
      return clamped * clamped * (3.0F - 2.0F * clamped);
   }

   private static int mix(int startColor, int endColor, float progress) {
      float clampedProgress = Math.max(0.0F, Math.min(1.0F, progress));
      int mixChannel2 = mixChannel(startColor >>> 24, endColor >>> 24, clampedProgress);
      int mixChannel3 = mixChannel(startColor >>> 16, endColor >>> 16, clampedProgress);
      int mixChannel4 = mixChannel(startColor >>> 8, endColor >>> 8, clampedProgress);
      int mixChannel5 = mixChannel(startColor, endColor, clampedProgress);
      return mixChannel2 << 24 | mixChannel3 << 16 | mixChannel4 << 8 | mixChannel5;
   }

   private static int mixChannel(int startColor, int endColor, float blend) {
      int startChannel = startColor & 0xFF;
      int endChannel = endColor & 0xFF;
      return Math.round(startChannel + (endChannel - startChannel) * blend);
   }

   @Override
   public int editorColor() {
      return UiTheme.accent();
   }

   @Override
   public boolean supportsHudFusion() {
      return true;
   }

   @Override
   public boolean hudFusionBorderEnabled() {
      return this.border.get();
   }

   @Override
   public boolean hudFusionBackgroundEnabled() {
      return this.background.get();
   }

   @Override
   public HudFusionManager.FusionStyle hudFusionStyle() {
      float scaleValue = this.scale.get().floatValue();
      return new HudFusionManager.FusionStyle(
         this.background.get(),
         this.backgroundColor.argb(),
         this.blur.get(),
         this.blurStrength.get().intValue() * 0.55F,
         this.shadow.get(),
         this.shadowStrength.get().intValue() * scaleValue,
         this.border.get(),
         this.borderRadius.get().floatValue() * scaleValue,
         this.borderWidth.get().floatValue() * scaleValue,
         this.borderMode.get(),
         this.borderColor.argb(),
         this.borderStart.argb(),
         this.borderEnd.argb()
      );
   }

   private record BoundModule(Module module, String name, String bind) {
   }

   private static final class RowAnimation {
      private float progress;

      private RowAnimation(float initialProgress) {
         this.progress = initialProgress;
      }
   }
}
