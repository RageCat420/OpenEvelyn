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
      float var3 = this.frameDelta();
      this.updateAnimations(list, var3);
      float scaleValue = this.scale.get().floatValue();
      float var5 = 13.0F * scaleValue;
      float var6 = 19.0F * scaleValue;
      float var7 = 3.5F * scaleValue;
      int var8 = Math.max(1, (int)((event.height() - var6 - var7 * 2.0F - 12.0F) / var5));
      if (list.size() > var8) {
         list = list.subList(0, var8);
      }

      float var9 = 7.2F * scaleValue;
      float var10 = 6.8F * scaleValue;
      float var11 = 132.0F * scaleValue;

      for (KeybindOverlayHUD.BoundModule boundModule : list) {
         var11 = Math.max(var11, 18.0F * scaleValue + SkijaUi.textWidth(boundModule.name(), var9) + SkijaUi.textWidth(boundModule.bind(), var10));
      }

      var11 = Math.min(var11, Math.max(4.0F, event.width() - 12.0F));
      float count = var7 * 2.0F + var6 + Math.max(1, list.size()) * var5;
      float var29 = this.renderX(event, var11);
      float var14 = this.renderY(event, count);
      float borderRadiusValue = Math.min(this.borderRadius.get().floatValue() * scaleValue, count * 0.5F);
      this.updateBounds(var11, count);
      if (!HudFusionManager.isFused(this, event)) {
         if (this.blur.get()) {
            HudRenderUtil.blur(event.canvas(), var29, var14, var11, count, borderRadiusValue, this.blurStrength.get().intValue() * 0.55F);
         }

         if (this.shadow.get()) {
            SkijaUi.dropShadowRounded(
               event.canvas(),
               var29,
               var14,
               var11,
               count,
               borderRadiusValue,
               2.0F * scaleValue,
               this.shadowStrength.get().intValue() * scaleValue,
               -1677721600
            );
         }

         if (this.background.get()) {
            HudRenderUtil.coloredSurface(event.canvas(), var29, var14, var11, count, borderRadiusValue, this.backgroundColor.argb(), HudFusionManager.Edges.NONE);
         }

         if (this.border.get()) {
            HudRenderUtil.border(
               event.canvas(),
               var29,
               var14,
               var11,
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

      float var16 = var14 + var7;
      SkijaUi.boldText(
         event.canvas(), "KEYBINDS", var29 + 6.0F * scaleValue, var16, var6, UiTheme.TEXT, 7.4F * scaleValue
      );
      SkijaUi.fill(
         event.canvas(),
         var29 + 6.0F * scaleValue,
         var16 + var6 - 1.0F * scaleValue,
         var11 - 12.0F * scaleValue,
         1.0F * scaleValue,
         UiTheme.withAlpha(UiTheme.accent(), 150)
      );
      if (list.isEmpty()) {
         SkijaUi.text(event.canvas(), "No keybinds", var29 + 6.0F * scaleValue, var16 + var6, var5, UiTheme.TEXT_FAINT, var10);
      } else {
         float var17 = var11 - 12.0F * scaleValue;

         for (int index = 0; index < list.size(); index++) {
            KeybindOverlayHUD.BoundModule boundModule2 = (KeybindOverlayHUD.BoundModule)list.get(index);
            float var20 = smooth(this.rowAnimations.get(boundModule2.module()).progress);
            float var21 = var16 + var6 + index * var5;
            float var22 = SkijaUi.textWidth(boundModule2.bind(), var10);
            String text2 = HudRenderUtil.fit(
               boundModule2.name(), Math.max(8.0F, var17 - var22 - 8.0F * scaleValue), var9, false
            );
            int var24 = mix(UiTheme.TEXT_MUTED, UiTheme.TEXT, var20);
            int var25 = mix(UiTheme.TEXT_FAINT, UiTheme.accent(), var20);
            float var26 = var29
               + 6.0F * scaleValue
               + (1.0F - var20) * 1.5F * scaleValue;
            SkijaUi.text(event.canvas(), text2, var26, var21, var5, var24, var9);
            SkijaUi.text(event.canvas(), boundModule2.bind(), var29 + var11 - 6.0F * scaleValue - var22, var21, var5, var25, var10);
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

   private void updateAnimations(List<KeybindOverlayHUD.BoundModule> list, float var2) {
      this.rowAnimations.keySet().removeIf(module2 -> module2.bind().isUnbound());

      for (KeybindOverlayHUD.BoundModule boundModule : list) {
         boolean var5 = boundModule.module().isEnabled();
         KeybindOverlayHUD.RowAnimation rowAnimation = this.rowAnimations
            .computeIfAbsent(boundModule.module(), var1x -> new KeybindOverlayHUD.RowAnimation(var5 ? 1.0F : 0.0F));
         float var7 = var5 ? 1.0F : 0.0F;
         rowAnimation.progress = rowAnimation.progress
            + (var7 - rowAnimation.progress) * (1.0F - (float)Math.exp(-12.0F * var2));
         if (Math.abs(var7 - rowAnimation.progress) < 0.001F) {
            rowAnimation.progress = var7;
         }
      }
   }

   private float frameDelta() {
      long var1 = System.nanoTime();
      float var3 = Math.min(
         0.1F, Math.max(0.0F, (float)(var1 - this.lastFrameNanos) / 1e+09F)
      );
      this.lastFrameNanos = var1;
      return var3;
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

   private static float smooth(float var0) {
      float var1 = Math.max(0.0F, Math.min(1.0F, var0));
      return var1 * var1 * (3.0F - 2.0F * var1);
   }

   private static int mix(int var0, int var1, float var2) {
      float var3 = Math.max(0.0F, Math.min(1.0F, var2));
      int var4 = mixChannel(var0 >>> 24, var1 >>> 24, var3);
      int var5 = mixChannel(var0 >>> 16, var1 >>> 16, var3);
      int var6 = mixChannel(var0 >>> 8, var1 >>> 8, var3);
      int var7 = mixChannel(var0, var1, var3);
      return var4 << 24 | var5 << 16 | var6 << 8 | var7;
   }

   private static int mixChannel(int var0, int var1, float var2) {
      int var3 = var0 & 0xFF;
      int var4 = var1 & 0xFF;
      return Math.round(var3 + (var4 - var3) * var2);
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

      private RowAnimation(float var1) {
         this.progress = var1;
      }
   }
}
