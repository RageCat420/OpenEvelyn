package Evelyn.visual.ui.hud;

import Evelyn.visual.Setsuna;
import Evelyn.visual.event.Listen;
import Evelyn.visual.event.events.Render2DEvent;
import Evelyn.visual.event.events.VanillaHudRenderEvent;
import Evelyn.visual.module.Category;
import Evelyn.visual.module.FlowerPortRuntime;
import Evelyn.visual.module.MenuThemes;
import Evelyn.visual.render.SkijaRenderer;
import Evelyn.visual.render.SkijaUi;
import Evelyn.visual.setting.settings.BooleanSetting;
import Evelyn.visual.setting.settings.ButtonSetting;
import Evelyn.visual.setting.settings.ColorSetting;
import Evelyn.visual.setting.settings.DoubleSetting;
import Evelyn.visual.setting.settings.EnumSetting;
import Evelyn.visual.setting.settings.IntSetting;
import Evelyn.visual.ui.UiTheme;
import Evelyn.visual.ui.prism.PrismSurfaces;
import Evelyn.visual.util.player.HealthDetectionUtils;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.ClipMode;
import io.github.humbleui.skija.Image;
import io.github.humbleui.skija.ImageFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.SamplingMode;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

public final class TargetHud extends EpsilonHudModule {
   public static final TargetHud INSTANCE = new TargetHud();
   public final EnumSetting<TargetHud.HealthDetection> healthDetection = this.add(new EnumSetting<>("Health Detection", TargetHud.HealthDetection.Hoplite));
   public final EnumSetting<TargetHud.Style> style = this.add(new EnumSetting<>("Style", TargetHud.Style.Setsuna));
   public final DoubleSetting scale = this.add(
      new DoubleSetting(
         "Scale",
         1.0,
         0.5,
         2.0,
         0.05
      )
   );
   public final DoubleSetting panelWidth = this.add(
      new DoubleSetting(
            "Width",
            220.0,
            220.0,
            700.0,
            1.0
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) || this.style.is(TargetHud.Style.Default))
   );
   public final DoubleSetting panelHeight = this.add(
      new DoubleSetting(
            "Height",
            72.0,
            60.0,
            140.0,
            1.0
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) || this.style.is(TargetHud.Style.Default))
   );
   public final DoubleSetting radius = this.add(
      new DoubleSetting(
            "Radius",
            14.0,
            0.0,
            24.0,
            0.5
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final ButtonSetting importBackground = this.add(
      new ButtonSetting("Import Background", this::importSetsunaBackground).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final ButtonSetting resetBackground = this.add(
      new ButtonSetting("Reset Background", this::resetSetsunaBackground)
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.hasCustomBackground())
   );
   public final IntSetting imageOpacity = this.add(
      new IntSetting("Image Opacity", 100, 0, 100, 1).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.hasCustomBackground())
   );
   public final BooleanSetting drawShadow = this.add(new BooleanSetting("Drop Shadow", true).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna)));
   public final BooleanSetting legacyShadow = this.add(new BooleanSetting("Shadow", true).visibleWhen(() -> !this.style.is(TargetHud.Style.Setsuna)));
   public final DoubleSetting shadowBlur = this.add(
      new DoubleSetting(
            "Shadow Blur",
            14.0,
            0.1,
            40.0,
            0.5
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) ? this.drawShadow.get() : this.legacyShadow.get())
   );
   public final ColorSetting shadowColor = this.add(
      new ColorSetting("Shadow Color", new Color(0, 0, 0, 140))
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) ? this.drawShadow.get() : this.legacyShadow.get())
   );
   public final EnumSetting<TargetHud.ColorMode> colorMode = this.add(
      new EnumSetting<>("Color Mode", TargetHud.ColorMode.Sync)
         .visibleWhen(() -> !this.style.is(TargetHud.Style.Setsuna) && !this.style.is(TargetHud.Style.Novoline))
   );
   public final ColorSetting customColor = this.add(
      new ColorSetting("Custom Color", new Color(255, 50, 50))
         .visibleWhen(
            () -> !this.style.is(TargetHud.Style.Setsuna) && !this.style.is(TargetHud.Style.Novoline) && this.colorMode.is(TargetHud.ColorMode.Custom)
         )
   );
   public final ColorSetting novolineAccent = this.add(
      new ColorSetting("Novoline Accent", new Color(101, 158, 181, 255), true).visibleWhen(() -> this.style.is(TargetHud.Style.Novoline))
   );
   public final ColorSetting novolineBackground = this.add(
      new ColorSetting("Novoline Background", new Color(35, 35, 35, 242), true).visibleWhen(() -> this.style.is(TargetHud.Style.Novoline))
   );
   public final DoubleSetting backgroundAlpha = this.add(
      new DoubleSetting(
            "Bg Alpha",
            180.0,
            0.0,
            255.0,
            1.0
         )
         .visibleWhen(() -> !this.style.is(TargetHud.Style.Setsuna) && !this.style.is(TargetHud.Style.Novoline))
   );
   public final BooleanSetting outline = this.add(
      new BooleanSetting("Outline", false).visibleWhen(() -> !this.style.is(TargetHud.Style.Setsuna) && !this.style.is(TargetHud.Style.Novoline))
   );
   public final BooleanSetting neonBorder = this.add(new BooleanSetting("Neon Border", true).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna)));
   public final DoubleSetting borderThickness = this.add(
      new DoubleSetting(
            "Border Thickness",
            1.6,
            0.5,
            4.0,
            0.1
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.neonBorder.get())
   );
   public final DoubleSetting healthBarHeight = this.add(
      new DoubleSetting(
            "Bar Height",
            8.5,
            6.0,
            24.0,
            0.5
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final DoubleSetting healthBarRadius = this.add(
      new DoubleSetting(
            "Bar Radius",
            4.5,
            0.0,
            12.0,
            0.5
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final BooleanSetting delayBar = this.add(new BooleanSetting("Delay Bar", false).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna)));
   public final BooleanSetting delayWait = this.add(
      new BooleanSetting("Delay Wait", true).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.delayBar.get())
   );
   public final DoubleSetting delayTime = this.add(
      new DoubleSetting(
            "Delay Time",
            250.0,
            0.0,
            500.0,
            20.0
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.delayBar.get() && this.delayWait.get())
   );
   public final DoubleSetting delaySpeed = this.add(
      new DoubleSetting(
            "Delay Speed",
            2.0,
            0.1,
            10.0,
            0.1
         )
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.delayBar.get())
   );
   public final BooleanSetting showHearts = this.add(new BooleanSetting("Show Hearts", true).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna)));
   public final BooleanSetting showEquipment = this.add(new BooleanSetting("Show Equipment", false).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna)));
   public final BooleanSetting showChestBadge = this.add(
      new BooleanSetting("Show Chest Badge", false).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final BooleanSetting showPing = this.add(new BooleanSetting("Show Ping", true).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna)));
   public final BooleanSetting showDistance = this.add(
      new BooleanSetting("Show Distance", true).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) || this.style.is(TargetHud.Style.ModelPreview))
   );
   public final ColorSetting backgroundColor = this.add(
      new ColorSetting("Background Color", new Color(18, 14, 30), false)
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && !this.hasCustomBackground())
   );
   public final ColorSetting borderColor = this.add(
      new ColorSetting("Border Color", new Color(160, 100, 255, 220)).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.neonBorder.get())
   );
   public final ColorSetting accentStart = this.add(
      new ColorSetting("Health Start", new Color(196, 130, 255, 255)).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final ColorSetting accentEnd = this.add(
      new ColorSetting("Health End", new Color(96, 165, 250, 255)).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna))
   );
   public final ColorSetting textColor = this.add(
      new ColorSetting("Text Color", new Color(238, 233, 255, 250))
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) || this.style.is(TargetHud.Style.ModelPreview) || this.style.is(TargetHud.Style.Novoline))
   );
   public final ColorSetting mutedTextColor = this.add(
      new ColorSetting("Muted Text Color", new Color(184, 176, 220, 220))
         .visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) || this.style.is(TargetHud.Style.ModelPreview))
   );
   public final ColorSetting heartColor = this.add(
      new ColorSetting("Heart Color", new Color(232, 68, 92, 255)).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.showHearts.get())
   );
   public final ColorSetting heartEmptyColor = this.add(
      new ColorSetting("Heart Empty Color", new Color(60, 45, 85, 210)).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.showHearts.get())
   );
   public final ColorSetting delayBarColor = this.add(
      new ColorSetting("Delay Bar Color", new Color(255, 255, 255, 90)).visibleWhen(() -> this.style.is(TargetHud.Style.Setsuna) && this.delayBar.get())
   );
   private static final long VISIBILITY_ANIMATION_DURATION_MS = 260L;
   private static final float SKIJA_FONT_UNIT = 12.15F;
   private static final long FRAME_MAX_AGE_NS = 500000000L;
   private static final float MODEL_PREVIEW_WIDTH = 150.0F;
   private static final float MODEL_PREVIEW_HEIGHT = 32.0F;
   private static final float NOVOLINE_WIDTH = 184.0F;
   private static final float NOVOLINE_HEIGHT = 69.0F;
   private static final long NOVOLINE_DAMAGE_HOLD_MS = 180L;
   private static final float NOVOLINE_DELAY_RESPONSE = 3.2F;
   private static final long MAX_BACKGROUND_BYTES = 25165824L;
   private static final long MAX_BACKGROUND_PIXELS = 32000000L;
   private static final Paint AA_PAINT = new Paint().setAntiAlias(true);
   private final ItemStack[] equipment = new ItemStack[5];
   private LivingEntity renderedTarget;
   private int lastTargetId = Integer.MIN_VALUE;
   private float visibilityProgress;
   private float displayedHealth;
   private float delayedHealth;
   private float lastKnownHealth = -1.0F;
   private float lastKnownMaximum = 1.0F;
   private long lastDamageTimeMs;
   private long lastVisibilityUpdateMs;
   private Canvas skijaCanvas;
   private List<TargetHud.TextureHole> collectingTextureHoles;
   private TargetHud.FrameState frameState;
   private Image customBackgroundImage;
   private boolean customBackgroundLoaded;

   private TargetHud() {
      super("Target HUD", Category.RENDER, 500, 610, 220.0F, 72.0F);
      this.setEnabled(true);
   }

   @Override
   protected void onDisable() {
      this.renderedTarget = null;
      this.visibilityProgress = 0.0F;
      this.lastVisibilityUpdateMs = 0L;
      this.frameState = null;
      this.closeCustomBackground();
      this.resetAnimatedState();
   }

   @Listen(priority = 100)
   private void onVanillaHud(VanillaHudRenderEvent vanillaHudRenderEvent) {
      if (this.noPlayer()) {
         this.renderedTarget = null;
         this.visibilityProgress = 0.0F;
         this.frameState = null;
      } else {
         LivingEntity target = this.resolveTarget();
         LivingEntity target2 = this.updateRenderedTarget(target);
         float var4 = easeOutSine(this.visibilityProgress);
         if (target2 != null && !(var4 <= 0.01F)) {
            float var5;
            if (target == target2) {
               float var6 = this.getDisplayHealth(target2);
               var5 = Math.max(
                  1.0F, Math.max(target2.getMaxHealth() + Math.max(0.0F, target2.getAbsorptionAmount()), var6)
               );
               this.lastKnownMaximum = var5;
               float var7 = vanillaHudRenderEvent.deltaTracker() == null
                  ? 0.05F
                  : vanillaHudRenderEvent.deltaTracker().getGameTimeDeltaTicks() / 20.0F;
               this.updateAnimatedHealth(target2, var6, var5, Mth.clamp(var7, 0.0F, 0.1F));
            } else {
               var5 = Math.max(1.0F, this.lastKnownMaximum);
               this.displayedHealth = Mth.clamp(this.displayedHealth, 0.0F, var5);
               this.delayedHealth = Mth.clamp(this.delayedHealth, 0.0F, var5);
            }

            float scaleValue = this.scale.get().floatValue();
            TargetHud.Bounds bounds = this.measuredBounds(scaleValue);
            float var8 = Math.min(bounds.width(), Math.max(4.0F, vanillaHudRenderEvent.width() - 12.0F));
            float var9 = Math.min(bounds.height(), Math.max(4.0F, vanillaHudRenderEvent.height() - 12.0F));
            float var10 = this.renderX(vanillaHudRenderEvent.width(), var8);
            float var11 = this.renderY(vanillaHudRenderEvent.height(), var9);
            this.updateBounds(var8, var9);
            if (this.style.is(TargetHud.Style.Novoline)) {
               this.renderNovolineNative(vanillaHudRenderEvent.graphics(), target2, var10, var11, var8, var9, scaleValue, var4, var5);
               this.frameState = null;
            } else {
               ArrayList list = new ArrayList();
               this.collectingTextureHoles = list;

               try {
                  if (this.style.is(TargetHud.Style.Setsuna)) {
                     this.renderSetsuna(vanillaHudRenderEvent.graphics(), target2, var10, var11, var8, var9, scaleValue, var4, var5);
                  } else {
                     this.renderMyau(vanillaHudRenderEvent.graphics(), target2, var10, var11, var8, var9, scaleValue, var4, var5);
                  }
               } finally {
                  this.collectingTextureHoles = null;
               }

               this.frameState = new TargetHud.FrameState(target2, var10, var11, var8, var9, scaleValue, var4, var5, List.copyOf(list), System.nanoTime());
            }
         } else {
            this.frameState = null;
         }
      }
   }

   @Listen(priority = 100)
   private void onRender2D(Render2DEvent event) {
      TargetHud.FrameState frameState2 = this.frameState;
      if (frameState2 != null && System.nanoTime() - frameState2.createdAtNs() <= 500000000L) {
         Canvas canvas2 = event.canvas();
         int var4 = this.opacityAlpha();
         int var5 = var4 >= 255 ? canvas2.save() : canvas2.saveLayerAlpha(null, Math.max(0, var4));

         for (TargetHud.TextureHole hole : frameState2.textureHoles()) {
            canvas2.clipRect(Rect.makeXYWH(hole.x(), hole.y(), hole.width(), hole.height()), ClipMode.DIFFERENCE, false);
         }

         this.skijaCanvas = canvas2;

         try {
            if (this.style.is(TargetHud.Style.Setsuna)) {
               this.renderSetsuna(null, frameState2.target(), frameState2.x(), frameState2.y(), frameState2.width(), frameState2.height(), frameState2.scale(), frameState2.animation(), frameState2.maximum());
            } else {
               this.renderMyau(null, frameState2.target(), frameState2.x(), frameState2.y(), frameState2.width(), frameState2.height(), frameState2.scale(), frameState2.animation(), frameState2.maximum());
            }
         } finally {
            this.skijaCanvas = null;
            canvas2.restoreToCount(var5);
         }
      }
   }

   @Override
   protected boolean usesSharedOpacityLayer() {
      return false;
   }

   public void renderPreview(Canvas canvas2, float var2, float var3, float var4, float var5) {
      if (canvas2 != null && !(var4 <= 1.0F) && !(var5 <= 1.0F)) {
         LocalPlayer player2 = this.mc.player;
         Canvas canvas = this.skijaCanvas;
         float var8 = this.displayedHealth;
         float var9 = this.delayedHealth;
         float var10 = this.lastKnownMaximum;
         int var11 = this.opacityAlpha() >= 255 ? canvas2.save() : canvas2.saveLayerAlpha(null, Math.max(0, this.opacityAlpha()));

         try {
            this.skijaCanvas = canvas2;
            if (player2 == null) {
               float var24 = Math.min(var4, 150.0F);
               float var25 = Math.min(var5, 48.0F);
               float var27 = var2 + (var4 - var24) * 0.5F;
               float var28 = var3 + (var5 - var25) * 0.5F;
               this.roundedRect(null, var27, var28, var24, var25, 7.0F, -434630876);
               String text2 = "Target HUD";
               this.drawText(
                  null,
                  text2,
                  var27 + (var24 - this.textWidth(text2, 0.58F)) * 0.5F,
                  var28 + (var25 - this.textHeight(0.58F)) * 0.5F,
                  0.58F,
                  this.textColor.argb(),
                  false
               );
               return;
            }

            float var12 = Math.max(1.0F, player2.getMaxHealth() + Math.max(0.0F, player2.getAbsorptionAmount()));
            this.displayedHealth = var12 * 0.72F;
            this.delayedHealth = var12 * 0.84F;
            this.lastKnownMaximum = var12;
            TargetHud.Bounds bounds = this.measuredBounds(1.0F);
            float var14 = Math.min(var4 / bounds.width(), var5 / bounds.height());
            var14 = Math.max(0.05F, var14);
            float var15 = bounds.width() * var14;
            float var16 = bounds.height() * var14;
            float var17 = var2 + (var4 - var15) * 0.5F;
            float var18 = var3 + (var5 - var16) * 0.5F;
            if (this.style.is(TargetHud.Style.Setsuna)) {
               this.renderSetsuna(null, player2, var17, var18, var15, var16, var14, 1.0F, var12);
            } else {
               this.renderMyau(null, player2, var17, var18, var15, var16, var14, 1.0F, var12);
               if (this.style.is(TargetHud.Style.Novoline)) {
                  float var19 = var17 + 69.0F * var14;
                  this.drawText(
                     null,
                     this.fitText(
                        player2.getName().getString(),
                        0.62F * var14,
                        Math.max(1.0F, var15 - 74.0F * var14)
                     ),
                     var19,
                     var18 + 4.0F * var14,
                     0.62F * var14,
                     this.textColor.argb(),
                     false
                  );
                  String text = String.format(Locale.ROOT, "%.1f", this.displayedHealth);
                  this.drawText(
                     null,
                     text,
                     var19,
                     var18 + 49.0F * var14,
                     0.48F * var14,
                     this.textColor.argb(),
                     false
                  );
                  this.drawText(
                     null,
                     "♥",
                     var19 + this.textWidth(text, 0.48F * var14) + 3.0F * var14,
                     var18 + 49.0F * var14,
                     0.48F * var14,
                     this.novolineAccent.argb(),
                     false
                  );
               }
            }
         } finally {
            this.skijaCanvas = canvas;
            this.displayedHealth = var8;
            this.delayedHealth = var9;
            this.lastKnownMaximum = var10;
            canvas2.restoreToCount(var11);
         }
      }
   }

   private TargetHud.Bounds measuredBounds(float var1) {
      if (this.style.is(TargetHud.Style.ModelPreview)) {
         return new TargetHud.Bounds(150.0F * var1, 32.0F * var1);
      } else {
         return this.style.is(TargetHud.Style.Novoline)
            ? new TargetHud.Bounds(184.0F * var1, 69.0F * var1)
            : new TargetHud.Bounds(this.panelWidth.get().floatValue() * var1, this.panelHeight.get().floatValue() * var1);
      }
   }

   private void renderSetsuna(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      float var10 = var3 + var5 * 0.5F;
      float var11 = var4 + var6 * 0.5F;
      float var12 = Mth.lerp(var8, var10, var3);
      float var13 = Mth.lerp(var8, var11, var4);
      float var14 = var5 * var8;
      float var15 = var6 * var8;
      float radiusValue = this.radius.get().floatValue() * var7 * var8;
      if (this.drawShadow.get()) {
         this.drawShadow(graphics, var12, var13, var14, var15, radiusValue, this.shadowBlur.get().floatValue() * var8, withAlpha(this.shadowColor.argb(), var8));
      }

      if (!this.drawCustomBackground(var12, var13, var14, var15, radiusValue, var8)) {
         this.targetPanel(graphics, var12, var13, var14, var15, radiusValue, withAlpha(this.backgroundColor.argb(), var8));
      }

      float var17 = 8.0F * var7;
      float var18 = Math.min(44.0F * var7, Math.max(4.0F, var6 - var17 * 2.0F));
      float var19 = var3 + var17;
      float var20 = var4 + (var6 - var18) * 0.5F;
      float var21 = Mth.lerp(var8, var10, var19);
      float var22 = Mth.lerp(var8, var11, var20);
      float var23 = var18 * var8;
      this.roundedRect(graphics, var21, var22, var23, var23, 8.0F * var7 * var8, withAlpha(-602139090, var8));
      this.drawHead(graphics, target, var21, var22, var23, var8);
      ItemStack stack = target instanceof Player targetPlayer ? targetPlayer.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
      if (this.showChestBadge.get() && !stack.isEmpty()) {
         float var69 = 18.0F * var7 * var8;
         float var26 = var21 - var69 * 0.3F;
         float var27 = var22 + var23 - var69 - 2.0F * var7 * var8;
         this.roundedRect(
            graphics, var26 - 2.0F * var8, var27 - 2.0F * var8, var69 + 4.0F * var8, var69 + 4.0F * var8, 5.0F * var7 * var8, withAlpha(-350480850, var8)
         );
         this.drawItem(graphics, stack, var26, var27, var69 / 16.0F, withAlpha(-350480850, var8));
      }

      float var70 = 82.0F * var7;
      float var71 = var3 + var5 - var17 - var70;
      float var72 = var19 + var18 + var17;
      float var28 = Math.max(20.0F, var71 - 6.0F * var7 - var72);
      float var29 = 0.72F * var7;
      float var30 = 0.5F * var7;
      float var31 = 0.55F * var7;
      float var32 = this.textHeight(var29);
      float var33 = 8.0F * var7;
      float healthBarHeightValue = this.healthBarHeight.get().floatValue() * var7;
      float var35 = 4.0F * var7;
      float var36 = var32 + var35 + var33 + var35 + healthBarHeightValue;
      float var37 = var4 + (var6 - var36) * 0.5F;
      float var38 = var37;
      float var39 = var38 + var32 + var35;
      float var40 = var39 + var33 + var35;
      float var41 = Mth.lerp(var8, var10, var72);
      float var42 = Mth.lerp(var8, var11, var38);
      float var43 = Mth.lerp(var8, var11, var39);
      float var44 = Mth.lerp(var8, var11, var40);
      float var45 = var28 * var8;
      float var46 = var29 * var8;
      float var47 = var30 * var8;
      float var48 = var31 * var8;
      float var49 = healthBarHeightValue * var8;
      float healthBarRadiusValue = this.healthBarRadius.get().floatValue() * var7 * var8;
      String text5 = this.fitText(target.getName().getString(), var46, Math.max(1.0F, var45 - 4.0F));
      this.drawText(graphics, text5, var41, var42, var46, withAlpha(this.textColor.argb(), var8), false);
      if (this.showHearts.get()) {
         this.drawHearts(graphics, var41, var43, var45, var33 * var8, var8);
      }

      float var52 = this.healthRatio(var9);
      float var53 = Mth.clamp(this.delayedHealth / Math.max(1.0F, var9), 0.0F, 1.0F);
      this.roundedRect(graphics, var41, var44, var45, var49, healthBarRadiusValue, withAlpha(-601481668, var8));
      if (this.delayBar.get() && this.delayedHealth > this.displayedHealth) {
         this.roundedRect(graphics, var41, var44, var45 * var53, var49, healthBarRadiusValue, withAlpha(this.delayBarColor.argb(), var8));
      }

      this.horizontalGradient(graphics, var41, var44, var45 * var52, var49, healthBarRadiusValue, withAlpha(this.accentStart.argb(), var8), withAlpha(this.accentEnd.argb(), var8));
      String text2 = String.format(Locale.ROOT, "%.1f", this.displayedHealth);
      String text3 = String.format(Locale.ROOT, " / %.1f", var9);
      float var56 = this.textWidth(text2, var48);
      float var57 = this.textWidth(text3, var48);
      float var58 = var41 + (var45 - var56 - var57) * 0.5F;
      float var59 = var44 + (var49 - this.textHeight(var48)) * 0.5F;
      this.drawText(graphics, text2, var58, var59, var48, withAlpha(this.textColor.argb(), var8), false);
      this.drawText(graphics, text3, var58 + var56, var59, var48, withAlpha(this.mutedTextColor.argb(), var8), false);
      float var60 = Mth.lerp(var8, var10, var71);
      float var61 = var70 * var8;
      if (this.showDistance.get()) {
         String text4 = String.format(Locale.ROOT, "Distance: %.1fm", this.mc.player.distanceTo(target));
         this.drawText(
            graphics,
            text4,
            var60 + var61 - this.textWidth(text4, var47),
            var42 + this.textHeight(var46) - this.textHeight(var47),
            var47,
            withAlpha(this.mutedTextColor.argb(), var8),
            false
         );
      }

      if (this.showPing.get()) {
         int var73 = this.ping(target);
         String text = var73 < 0 ? "-ms" : var73 + "ms";
         int var64 = this.pingColor(var73);
         float var65 = 12.0F * var7 * var8;
         float var66 = this.textWidth(text, var47);
         float var67 = var60 + var61 - var66;
         float var68 = var43 + (var33 * var8 - var65) * 0.5F;
         this.drawSignal(graphics, var67 - var65 - 4.0F * var7 * var8, var68, var65, var73, var64, var8);
         this.drawText(graphics, text, var67, var43 + (var33 * var8 - this.textHeight(var47)) * 0.5F, var47, withAlpha(var64, var8), false);
      }

      if (this.showEquipment.get()) {
         this.drawEquipment(graphics, target, var60, var44 + (var49 - 16.0F * var7 * var8) * 0.5F, var61, 16.0F * var7 * var8, withAlpha(-602139090, var8));
      }

      if (this.neonBorder.get()) {
         this.roundedOutline(
            graphics, var12, var13, var14, var15, radiusValue, this.borderThickness.get().floatValue() * var7 * var8, withAlpha(this.borderColor.argb(), var8)
         );
      }
   }

   private void importSetsunaBackground() {
      String text = TinyFileDialogs.tinyfd_openFileDialog(
         "Import Target HUD background", this.mc.gameDirectory.getAbsolutePath(), null, "PNG, JPG, BMP, or GIF image", false
      );
      if (text != null && !text.isBlank()) {
         Path path3 = Path.of(text);
         Path path = customBackgroundPath();
         Path path2 = path.resolveSibling(path.getFileName() + ".tmp");

         try {
            if (!Files.isRegularFile(path3)) {
               throw new IOException("The selected image does not exist.");
            }

            long var5 = Files.size(path3);
            if (var5 <= 0L || var5 > 25165824L) {
               throw new IOException("The image must be smaller than 24 MB.");
            }

            BufferedImage bufferedImage = decodeBackground(path3);
            Files.createDirectories(path.getParent());
            if (!ImageIO.write(bufferedImage, "png", path2.toFile())) {
               throw new IOException("The image could not be converted to PNG.");
            }

            Image image2 = Image.makeFromEncoded(Files.readAllBytes(path2));
            if (image2 == null) {
               throw new IOException("The converted image could not be loaded.");
            }

            try {
               moveReplacing(path2, path);
            } catch (IOException error) {
               image2.close();
               throw error;
            }

            this.replaceCustomBackground(image2);
            this.customBackgroundLoaded = true;
         } catch (IOException | RuntimeException var20) {
            Setsuna.LOGGER.warn("Unable to import Target HUD background {}", path3, var20);
            showBackgroundError(var20.getMessage());
         } finally {
            try {
               Files.deleteIfExists(path2);
            } catch (IOException error2) {
            }
         }
      }
   }

   private void resetSetsunaBackground() {
      try {
         Files.deleteIfExists(customBackgroundPath());
         this.closeCustomBackground();
      } catch (IOException error) {
         Setsuna.LOGGER.warn("Unable to reset Target HUD background", error);
         showBackgroundError(error.getMessage());
      }
   }

   private boolean drawCustomBackground(float var1, float var2, float var3, float var4, float var5, float var6) {
      if (this.skijaCanvas != null && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         Image image = this.customBackground();
         if (image == null) {
            return false;
         }

         float var8 = image.getWidth();
         float var9 = image.getHeight();
         float var10 = var3 / var4;
         float var11 = var8 / var9;
         float var12 = var8;
         float var13 = var9;
         if (var10 > var11) {
            var13 = var8 / var10;
         } else {
            var12 = var9 * var10;
         }

         float var14 = (var8 - var12) * 0.5F;
         float var15 = (var9 - var13) * 0.5F;
         float var16 = Math.max(0.0F, Math.min(var5, Math.min(var3, var4) * 0.5F));
         this.skijaCanvas.save();

         try {
            this.skijaCanvas.clipRRect(RRect.makeXYWH(var1, var2, var3, var4, var16), ClipMode.INTERSECT, true);
            AA_PAINT.setMode(PaintMode.FILL)
               .setShader(null)
               .setImageFilter(null)
               .setColor(-1)
               .setAlpha(Math.round(255.0F * var6 * this.imageOpacity.get().intValue() / 100.0F));
            this.skijaCanvas
               .drawImageRect(image, Rect.makeXYWH(var14, var15, var12, var13), Rect.makeXYWH(var1, var2, var3, var4), SamplingMode.MITCHELL, AA_PAINT, true);
         } finally {
            AA_PAINT.setAlpha(255);
            this.skijaCanvas.restore();
         }

         return true;
      } else {
         return false;
      }
   }

   private Image customBackground() {
      if (!this.customBackgroundLoaded) {
         this.customBackgroundLoaded = true;
         Path path = customBackgroundPath();
         if (Files.isRegularFile(path)) {
            try {
               this.customBackgroundImage = Image.makeFromEncoded(Files.readAllBytes(path));
            } catch (IOException | RuntimeException var3) {
               Setsuna.LOGGER.warn("Unable to load Target HUD background {}", path, var3);
            }
         }
      }

      return this.customBackgroundImage;
   }

   private boolean hasCustomBackground() {
      return this.customBackgroundImage != null || Files.isRegularFile(customBackgroundPath());
   }

   private void replaceCustomBackground(Image image) {
      Image image2 = this.customBackgroundImage;
      this.customBackgroundImage = image;
      if (image2 != null && image2 != image) {
         image2.close();
      }
   }

   private void closeCustomBackground() {
      if (this.customBackgroundImage != null) {
         this.customBackgroundImage.close();
         this.customBackgroundImage = null;
      }

      this.customBackgroundLoaded = false;
   }

   private static BufferedImage decodeBackground(Path path) throws IOException {
      try (ImageInputStream imageInputStream = ImageIO.createImageInputStream(path.toFile())) {
         if (imageInputStream == null) {
            throw new IOException("The selected file is not a supported image.");
         }

         Iterator iterator = ImageIO.getImageReaders(imageInputStream);
         if (!iterator.hasNext()) {
            throw new IOException("Use a PNG, JPG, BMP, or GIF image.");
         }

         ImageReader imageReader = (ImageReader)iterator.next();

         try {
            imageReader.setInput(imageInputStream, true, true);
            int var4 = imageReader.getWidth(0);
            int var5 = imageReader.getHeight(0);
            if (var4 <= 0 || var5 <= 0 || (long)var4 * var5 > 32000000L) {
               throw new IOException("The image resolution is too large.");
            } else {
               BufferedImage bufferedImage = imageReader.read(0);
               if (bufferedImage == null) {
                  throw new IOException("The selected image could not be decoded.");
               } else {
                  return bufferedImage;
               }
            }
         } finally {
            imageReader.dispose();
         }
      }
   }

   private static Path customBackgroundPath() {
      return Setsuna.mc().gameDirectory.toPath().resolve("Evelyncfg/visual").resolve("assets").resolve("target-hud-background.png");
   }

   private static void moveReplacing(Path path, Path path2) throws IOException {
      try {
         Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
      } catch (AtomicMoveNotSupportedException error) {
         Files.move(path, path2, StandardCopyOption.REPLACE_EXISTING);
      }
   }

   private static void showBackgroundError(String text) {
      TinyFileDialogs.tinyfd_messageBox(
         "Target HUD background", text != null && !text.isBlank() ? text : "The selected image could not be imported.", "ok", "error", 1
      );
   }

   private void renderMyau(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      int var10 = this.myauAccent(0L);
      if (this.legacyShadow.get()) {
         float var11 = this.style.is(TargetHud.Style.Novoline) ? 0.0F : 8.0F * var7;
         this.drawShadow(
            graphics,
            var3,
            var4,
            var5,
            var6,
            var11,
            Math.max(2.0F, this.shadowBlur.get().floatValue() * 0.55F),
            withAlpha(this.shadowColor.argb(), var8)
         );
      }

      switch ((TargetHud.Style)this.style.get()) {
         case Default:
            this.renderDefault(graphics, target, var3, var4, var5, var6, var7, var8, var9, var10);
            break;
         case ModelPreview:
            this.renderModelPreview(graphics, target, var3, var4, var5, var6, var7, var8, var9);
            break;
         case Novoline:
            this.renderNovoline(graphics, target, var3, var4, var5, var6, var7, var8, var9);
      }
   }

   private void renderDefault(
      GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7, float var8, float var9, int var10
   ) {
      float var11 = 6.0F * var7;
      this.targetPanel(graphics, var3, var4, var5, var6, var11, this.legacyBackground(0, var8));
      float var12 = 6.0F * var7;
      float var13 = var6 - var12 * 2.0F;
      this.drawHead(graphics, target, var3 + var12, var4 + var12, var13, var8);
      float var14 = var3 + var12 + var13 + var12;
      float var15 = 0.62F * var7;
      this.drawText(graphics, target.getName().getString(), var14, var4 + var12, var15, withAlpha(-1, var8), false);
      float var16 = this.healthRatio(var9);
      float var17 = var4 + var6 - var12 - 6.0F * var7;
      float var18 = Math.max(2.0F, var5 - (var14 - var3) - var12);
      this.roundedRect(graphics, var14, var17, var18, 6.0F * var7, 3.0F * var7, withAlpha(2013265920, var8));
      this.roundedRect(graphics, var14, var17, Math.max(2.0F, var18 * var16), 6.0F * var7, 3.0F * var7, withAlpha(healthColor(var16), var8));
      this.drawText(
         graphics,
         String.format(Locale.ROOT, "%.1f❤", this.displayedHealth),
         var14,
         var4 + var12 + this.textHeight(var15) + 2.0F * var7,
         0.5F * var7,
         withAlpha(var10, var8),
         false
      );
      if (this.outline.get()) {
         this.roundedOutline(graphics, var3, var4, var5, var6, var11, 1.5F * var7, withAlpha(var10, var8));
      }
   }

   private void renderModelPreview(
      GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7, float var8, float var9
   ) {
      float var10 = 4.0F * var7;
      this.targetPanel(graphics, var3, var4, var5, var6, var10, this.legacyBackground(1183766, var8));
      this.fillRect(graphics, var3, var4, Math.min(2.0F * var7, var5), var6, withAlpha(this.myauAccent(0L), var8));
      float var11 = 3.0F * var7;
      float var12 = Math.min(24.0F * var7, Math.max(4.0F, var6 - var11 * 2.0F));
      float var13 = var3 + 2.0F * var7 + var11;
      float var14 = var4 + (var6 - var12) * 0.5F;
      boolean var15 = target instanceof Player;
      float var16 = var15 ? var13 + var12 + 4.0F * var7 : var13;
      float var17 = var3 + var5 - var11;
      if (var15) {
         this.drawHead(graphics, target, var13, var14, var12, var8);
      }

      float var18 = 0.45F * var7;
      String text2 = String.format(Locale.ROOT, "%.1fm", this.mc.player.distanceTo(target));
      float var20 = this.showDistance.get() ? this.textWidth(text2, var18) : 0.0F;
      float var21 = Math.max(1.0F, var17 - var16 - var20 - (this.showDistance.get() ? 3.0F * var7 : 0.0F));
      String text3 = this.fitText(target.getName().getString(), 0.55F * var7, var21);
      this.drawText(graphics, text3, var16, var4 + 3.0F * var7, 0.55F * var7, withAlpha(this.textColor.argb(), var8), false);
      if (this.showDistance.get()) {
         this.drawText(graphics, text2, var17 - var20, var4 + 3.0F * var7, var18, withAlpha(this.mutedTextColor.argb(), var8), false);
      }

      String text = String.format(Locale.ROOT, "HP: %.1f/%.1f", this.displayedHealth, var9);
      this.drawText(graphics, text, var16, var4 + 14.0F * var7, 0.42F * var7, withAlpha(healthColor(this.healthRatio(var9)), var8), false);
      float var24 = var16;
      float var25 = var4 + var6 - 7.0F * var7;
      float var26 = Math.max(2.0F, var17 - var24);
      float var27 = this.healthRatio(var9);
      this.roundedRect(graphics, var24, var25, var26, 4.0F * var7, 2.0F * var7, withAlpha(-2143009724, var8));
      this.roundedRect(graphics, var24, var25, Math.max(2.0F, var26 * var27), 4.0F * var7, 2.0F * var7, withAlpha(healthColor(var27), var8));
      if (this.outline.get()) {
         this.roundedOutline(graphics, var3, var4, var5, var6, var10, 1.0F * var7, withAlpha(this.myauAccent(0L), var8));
      }
   }

   private void renderNovolineNative(
      GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7, float var8, float var9
   ) {
      SkijaRenderer.renderMainTarget(
         var9x -> {
            int var10x = this.opacityAlpha() >= 255 ? var9x.save() : var9x.saveLayerAlpha(null, Math.max(0, this.opacityAlpha()));
            this.skijaCanvas = var9x;

            try {
               if (this.legacyShadow.get()) {
                  this.drawShadow(
                     null,
                     var3,
                     var4,
                     var5,
                     var6,
                     0.0F,
                     Math.max(2.0F, this.shadowBlur.get().floatValue() * 0.55F),
                     withAlpha(this.shadowColor.argb(), var8)
                  );
               }

               this.renderNovoline(null, target, var3, var4, var5, var6, var7, var8, var9);
            } finally {
               this.skijaCanvas = null;
               var9x.restoreToCount(var10x);
            }
         }
      );
      String text3 = this.fitMinecraftText(target.getName().getString(), 88);
      String text2 = String.format(Locale.ROOT, "%.1f", this.displayedHealth);
      int var12 = this.applyOpacity(withAlpha(this.textColor.argb(), var8));
      int var13 = this.applyOpacity(withAlpha(this.novolineAccent.argb(), var8));
      graphics.pose().pushMatrix();
      graphics.pose().translate(var3, var4);
      graphics.pose().scale(var7, var7);
      graphics.pose().pushMatrix();
      graphics.pose().translate(69.0F, 3.0F);
      graphics.pose().scale(1.25F, 1.25F);
      graphics.text(this.mc.font, text3, 0, 0, var12, true);
      graphics.pose().popMatrix();
      graphics.text(this.mc.font, text2, 69, 50, var12, true);
      graphics.text(this.mc.font, "♥", 72 + this.mc.font.width(text2), 50, var13, true);
      graphics.pose().popMatrix();
   }

   private void renderNovoline(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7, float var8, float var9) {
      int var10 = withAlpha(this.novolineAccent.argb(), var8);
      int var11 = withAlpha(this.novolineBackground.argb(), var8);
      if (MenuThemes.isPrism()) {
         this.targetPanel(graphics, var3, var4, var5, var6, 2.0F * var7, var11);
      } else {
         this.fillRect(graphics, var3, var4, var5, var6, withAlpha(-15658220, var8));
         this.fillRect(graphics, var3 + var7, var4 + var7, Math.max(1.0F, var5 - 2.0F * var7), Math.max(1.0F, var6 - 2.0F * var7), var11);
      }

      this.fillRect(graphics, var3 + var7, var4 + var7, Math.max(1.0F, var5 - 2.0F * var7), var7, withAlpha(-13354693, var8 * 0.72F));
      float var12 = var3 + var7;
      float var13 = var4 + 3.0F * var7;
      float var14 = 64.0F * var7;
      this.fillRect(graphics, var12, var13, var14, var14, withAlpha(-16250615, var8));
      this.drawHead(graphics, target, var12 + var7, var13 + var7, 62.0F * var7, var8, 0.0F);
      this.fillRect(graphics, var3 + 65.0F * var7, var4 + 2.0F * var7, 2.0F * var7, Math.max(1.0F, var6 - 4.0F * var7), withAlpha(-15592427, var8));
      float var15 = var3 + 69.0F * var7;
      float var16 = var3 + var5 - 4.0F * var7;
      float var17 = Math.max(2.0F, var16 - var15);
      float var18 = var4 + 30.0F * var7;
      float var19 = 13.0F * var7;
      this.fillRect(graphics, var15, var18, var17, var19, withAlpha(-12498869, var8));
      float var20 = var18 + var7;
      float var21 = Math.max(1.0F, var19 - 2.0F * var7);
      float var22 = Mth.clamp(this.delayedHealth / Math.max(1.0F, var9), 0.0F, 1.0F);
      float var23 = this.healthRatio(var9);
      if (var22 > var23) {
         this.fillRect(graphics, var15, var20, var17 * var22, var21, withAlpha(mixColor(this.novolineAccent.argb(), -1, 0.45F), var8 * 0.7F));
      }

      this.fillRect(graphics, var15, var20, var17 * var23, var21, var10);
   }

   private void drawHead(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6) {
      this.drawHead(graphics, target, var3, var4, var5, var6, Math.min(8.0F, var5 * 0.18F));
   }

   private void drawHead(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, float var7) {
      if (this.skijaCanvas != null) {
         Identifier id = this.resolveSkinTexture(target);
         if (id != null) {
            try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(id)) {
               if (borrowedImage != null) {
                  float var24 = borrowedImage.image().getWidth();
                  float var25 = borrowedImage.image().getHeight();
                  Rect rect = Rect.makeXYWH(var3, var4, var5, var5);
                  float var13 = Math.max(0.0F, Math.min(var7, var5 * 0.5F));
                  this.skijaCanvas.save();

                  try {
                     this.skijaCanvas.clipRRect(RRect.makeXYWH(var3, var4, var5, var5, var13), ClipMode.INTERSECT, true);
                     AA_PAINT.setMode(PaintMode.FILL).setShader(null).setColor(-1).setAlpha(Math.round(var6 * 255.0F));
                     this.drawSkinLayer(borrowedImage, rect, var24, var25, 8.0F, 8.0F);
                     this.drawSkinLayer(borrowedImage, rect, var24, var25, 40.0F, 8.0F);
                     return;
                  } finally {
                     AA_PAINT.setAlpha(255);
                     this.skijaCanvas.restore();
                  }
               }
            } catch (Throwable error) {
            }
         }

         int var23 = this.style.is(TargetHud.Style.Novoline) ? this.novolineAccent.argb() : this.myauAccent(0L);
         this.roundedRect(
            null,
            var3,
            var4,
            var5,
            var5,
            Math.max(0.0F, Math.min(var7, var5 * 0.5F)),
            withAlpha(var23, var6 * 0.72F)
         );
         String text = target.getName().getString();
         String text2 = text.isBlank() ? "?" : text.substring(0, 1).toUpperCase(Locale.ROOT);
         float var12 = Math.max(0.5F, var5 / 12.15F * 0.46F);
         this.drawText(
            null,
            text2,
            var3 + (var5 - this.textWidth(text2, var12)) * 0.5F,
            var4 + (var5 - this.textHeight(var12)) * 0.5F,
            var12,
            withAlpha(-1, var6),
            true
         );
      }
   }

   private Identifier resolveSkinTexture(LivingEntity target) {
      if (target instanceof Player targetPlayer) {
         if (this.mc.getConnection() != null) {
            PlayerInfo info = this.mc.getConnection().getPlayerInfo(targetPlayer.getUUID());
            if (info != null && info.getSkin() != null && info.getSkin().body() != null) {
               Identifier id = info.getSkin().body().texturePath();
               if (id != null) {
                  return id;
               }
            }
         }

         return target instanceof AbstractClientPlayer player && player.getSkin() != null && player.getSkin().body() != null
            ? player.getSkin().body().texturePath()
            : null;
      } else {
         return null;
      }
   }

   private void drawSkinLayer(SkijaRenderer.BorrowedImage borrowedImage, Rect rect, float var3, float var4, float var5, float var6) {
      Rect rect2 = Rect.makeLTRB(
         var5 / 64.0F * var3,
         var6 / 64.0F * var4,
         (var5 + 8.0F) / 64.0F * var3,
         (var6 + 8.0F) / 64.0F * var4
      );
      this.skijaCanvas.drawImageRect(borrowedImage.image(), rect2, rect, SamplingMode.DEFAULT, AA_PAINT, true);
   }

   private void drawEquipment(GuiGraphicsExtractor graphics, LivingEntity target, float var3, float var4, float var5, float var6, int var7) {
      if (graphics != null && !(var6 < 4.0F)) {
         this.equipment[0] = target.getMainHandItem();
         this.equipment[1] = target.getItemBySlot(EquipmentSlot.HEAD);
         this.equipment[2] = target.getItemBySlot(EquipmentSlot.CHEST);
         this.equipment[3] = target.getItemBySlot(EquipmentSlot.LEGS);
         this.equipment[4] = target.getItemBySlot(EquipmentSlot.FEET);
         float var8 = 2.0F;
         float count = this.equipment.length * var6 + (this.equipment.length - 1) * var8;
         float var10 = var3 + var5 - count;
         float var11 = var6 / 16.0F;

         for (int index = 0; index < this.equipment.length; index++) {
            ItemStack stack = this.equipment[index];
            if (stack != null && !stack.isEmpty()) {
               this.drawItem(graphics, stack, var10 + index * (var6 + var8), var4, var11, var7);
            }
         }
      }
   }

   private void drawItem(GuiGraphicsExtractor graphics, ItemStack stack, float var3, float var4, float var5, int var6) {
      if (graphics != null && stack != null && !stack.isEmpty() && !(var5 <= 0.0F)) {
         float var7 = 16.0F * var5;
         if (this.collectingTextureHoles != null) {
            this.collectingTextureHoles.add(new TargetHud.TextureHole(var3, var4, var7, var7));
         }

         graphics.pose().pushMatrix();
         graphics.pose().translate(var3, var4);
         graphics.pose().scale(var5, var5);
         graphics.fill(0, 0, 16, 16, var6);
         graphics.item(stack, 0, 0);
         graphics.itemDecorations(this.mc.font, stack, 0, 0);
         graphics.pose().popMatrix();
      }
   }

   private void drawHearts(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, float var6) {
      if (this.skijaCanvas != null) {
         byte var7 = 10;
         float var8 = Math.max(4.0F, var5);
         float var9 = Math.max(1.0F, var8 * 0.18F);
         float var10 = var7 * var8 + (var7 - 1) * var9;
         if (var10 > var4 && var10 > 0.0F) {
            float var11 = var4 / var10;
            var8 = Math.max(2.0F, var8 * var11);
            var9 = Math.max(0.5F, var9 * var11);
         }

         int var18 = Math.round(Math.min(this.displayedHealth, 20.0F));
         int var12 = withAlpha(this.heartEmptyColor.argb(), var6);
         int var13 = withAlpha(this.heartColor.argb(), var6);

         for (int index = 0; index < var7; index++) {
            float var15 = var2 + index * (var8 + var9);
            int var16 = index * 2;
            SkijaUi.boldText(this.skijaCanvas, "♥", var15, var3, var8, var12, var8);
            int var17 = var18 - var16;
            if (var17 >= 2) {
               SkijaUi.boldText(this.skijaCanvas, "♥", var15, var3, var8, var13, var8);
            } else if (var17 == 1) {
               this.skijaCanvas.save();
               this.skijaCanvas.clipRect(Rect.makeXYWH(var15, var3, var8 * 0.5F, var8), ClipMode.INTERSECT, true);
               SkijaUi.boldText(this.skijaCanvas, "♥", var15, var3, var8, var13, var8);
               this.skijaCanvas.restore();
            }
         }
      }
   }

   private void drawSignal(GuiGraphicsExtractor graphics, float var2, float var3, float var4, int var5, int var6, float var7) {
      float var8 = var4 / 4.5F;
      float var9 = var4 / 12.0F;
      int var10 = var5 < 0 ? 0 : (var5 < 60 ? 4 : (var5 < 120 ? 3 : (var5 < 250 ? 2 : 1)));

      for (int index = 0; index < 4; index++) {
         float var12 = var4 * (0.35F + index * 0.22F);
         int var13 = index < var10 ? var6 : withAlpha(var6, 0.25F);
         this.roundedRect(graphics, var2 + index * (var8 + var9), var3 + var4 - var12, var8, var12, var8 * 0.35F, withAlpha(var13, var7));
      }
   }

   private LivingEntity resolveTarget() {
      LivingEntity target2 = FlowerPortRuntime.target();
      if (this.isRenderableTarget(target2)) {
         return target2;
      } else {
         return this.mc.screen instanceof HudEditorScreen && this.mc.player != null ? this.mc.player : null;
      }
   }

   private boolean isRenderableTarget(LivingEntity target) {
      return target != null && target != this.mc.player && target.level() == this.mc.level && target.isAlive() && !target.isDeadOrDying();
   }

   private LivingEntity updateRenderedTarget(LivingEntity target) {
      long var2 = System.currentTimeMillis();
      if (this.lastVisibilityUpdateMs == 0L) {
         this.lastVisibilityUpdateMs = var2;
      }

      float var4 = Mth.clamp(
         (float)(var2 - this.lastVisibilityUpdateMs) / 260.0F, 0.0F, 1.0F
      );
      this.lastVisibilityUpdateMs = var2;
      if (target != null) {
         this.renderedTarget = target;
         this.visibilityProgress = Math.min(1.0F, this.visibilityProgress + var4);
         return this.renderedTarget;
      } else if (this.renderedTarget == null) {
         this.visibilityProgress = 0.0F;
         return null;
      } else {
         this.visibilityProgress = Math.max(0.0F, this.visibilityProgress - var4);
         if (this.visibilityProgress <= 0.01F) {
            this.renderedTarget = null;
            this.resetAnimatedState();
            return null;
         } else {
            return this.renderedTarget;
         }
      }
   }

   private void updateAnimatedHealth(LivingEntity target, float var2, float var3, float var4) {
      var2 = Mth.clamp(var2, 0.0F, var3);
      int var5 = target.getId();
      if (var5 != this.lastTargetId) {
         this.lastTargetId = var5;
         this.displayedHealth = var2;
         this.delayedHealth = var2;
         this.lastKnownHealth = var2;
         this.lastKnownMaximum = var3;
         this.lastDamageTimeMs = 0L;
      } else {
         if (this.lastKnownHealth >= 0.0F && var2 < this.lastKnownHealth) {
            this.lastDamageTimeMs = System.currentTimeMillis();
         }

         float var6 = Mth.clamp(var4 * 10.0F, 0.0F, 1.0F);
         this.displayedHealth = Mth.lerp(var6, this.displayedHealth, var2);
         this.delayedHealth = this.updateDelayedHealth(var2, var4);
         this.lastKnownHealth = var2;
         this.lastKnownMaximum = var3;
         this.displayedHealth = Mth.clamp(this.displayedHealth, 0.0F, var3);
         this.delayedHealth = Mth.clamp(this.delayedHealth, 0.0F, var3);
      }
   }

   private float updateDelayedHealth(float var1, float var2) {
      boolean var3 = this.style.is(TargetHud.Style.Novoline);
      if ((this.delayBar.get() || var3) && !(var1 >= this.delayedHealth)) {
         long delayTimeValue = var3 ? 180L : this.delayTime.get().longValue();
         boolean var6 = var3 || this.delayWait.get();
         if (var6 && System.currentTimeMillis() - this.lastDamageTimeMs < delayTimeValue) {
            return this.delayedHealth;
         }

         float delaySpeedValue = var3 ? 3.2F : this.delaySpeed.get().floatValue() * 2.0F;
         float var8 = Mth.clamp(var2 * delaySpeedValue, 0.0F, 1.0F);
         return Mth.lerp(var8, this.delayedHealth, var1);
      } else {
         return var1;
      }
   }

   private void resetAnimatedState() {
      this.lastTargetId = Integer.MIN_VALUE;
      this.displayedHealth = 0.0F;
      this.delayedHealth = 0.0F;
      this.lastKnownHealth = -1.0F;
      this.lastKnownMaximum = 1.0F;
      this.lastDamageTimeMs = 0L;
   }

   private float healthRatio(float var1) {
      return Mth.clamp(this.displayedHealth / Math.max(1.0F, var1), 0.0F, 1.0F);
   }

   private float getDisplayHealth(LivingEntity target) {
      return HealthDetectionUtils.getHealth(target);
   }

   private int myauAccent(long var1) {
      return switch ((TargetHud.ColorMode)this.colorMode.get()) {
         case Sync -> UiTheme.accent();
         case Custom -> this.customColor.argb();
         case Health -> healthColor(this.healthRatio(this.lastKnownMaximum));
         case Astolfo -> {
            float var3 = (float)((System.currentTimeMillis() + var1) % 3000L) / 3000.0F;
            float var4 = var3 > 0.5F ? 1.0F - var3 : var3 + 0.5F;
            yield 0xFF000000 | Color.HSBtoRGB(var4, 0.5F, 1.0F) & 16777215;
         }
      };
   }

   private int legacyBackground(int var1, float var2) {
      return this.legacyBackground(var1, var2, 1.0F);
   }

   private int legacyBackground(int var1, float var2, float var3) {
      int backgroundAlphaValue = Mth.clamp(Math.round(this.backgroundAlpha.get().floatValue() * var2 * var3), 0, 255);
      return backgroundAlphaValue << 24 | var1 & 16777215;
   }

   private static int healthColor(float var0) {
      float var1 = Mth.clamp(var0, 0.0F, 1.0F);
      int var2;
      int var3;
      if (var1 < 0.5F) {
         var2 = 255;
         var3 = Math.round(var1 * 2.0F * 255.0F);
      } else {
         var2 = Math.round(
            (1.0F - (var1 - 0.5F) * 2.0F)
               * 255.0F
         );
         var3 = 255;
      }

      return 0xFF000000 | var2 << 16 | var3 << 8;
   }

   private int ping(LivingEntity target) {
      if (target instanceof Player targetPlayer && this.mc.getConnection() != null) {
         PlayerInfo info = this.mc.getConnection().getPlayerInfo(targetPlayer.getUUID());
         return info == null ? -1 : info.getLatency();
      } else {
         return -1;
      }
   }

   private int pingColor(int var1) {
      if (var1 < 0) {
         return this.mutedTextColor.argb();
      } else if (var1 < 80) {
         return -428286836;
      } else {
         return var1 < 200 ? -419709148 : -419925647;
      }
   }

   private void drawText(GuiGraphicsExtractor graphics, String text2, float var3, float var4, float var5, int var6, boolean var7) {
      if (text2 != null && !text2.isEmpty() && !(var5 <= 0.01F) && (var6 >>> 24 & 0xFF) != 0) {
         if (this.skijaCanvas != null) {
            float var8 = var5 * 12.15F;
            float var9 = this.textHeight(var5);
            if (var7) {
               int var10 = Math.max(1, (var6 >>> 24 & 0xFF) / 3);
               SkijaUi.text(this.skijaCanvas, text2, var3 + 0.55F, var4 + 0.55F, var9, var10 << 24, var8);
            }

            SkijaUi.text(this.skijaCanvas, text2, var3, var4, var9, var6, var8);
         }
      }
   }

   private float textWidth(String text, float var2) {
      return SkijaUi.textWidth(text == null ? "" : text, var2 * 12.15F);
   }

   private float textHeight(float var1) {
      return var1 * 12.15F;
   }

   private String fitText(String text, float var2, float var3) {
      String text2 = text == null ? "" : text;
      if (this.textWidth(text2, var2) <= var3) {
         return text2;
      }

      String text3 = "...";

      while (!text2.isEmpty() && this.textWidth(text2 + text3, var2) > var3) {
         text2 = text2.substring(0, text2.length() - 1);
      }

      return text2.isEmpty() ? "" : text2 + text3;
   }

   private String fitMinecraftText(String text, int var2) {
      String text2 = text == null ? "" : text;
      if (this.mc.font.width(text2) <= var2) {
         return text2;
      }

      String text3 = "...";

      while (!text2.isEmpty() && this.mc.font.width(text2 + text3) > var2) {
         text2 = text2.substring(0, text2.length() - 1);
      }

      return text2.isEmpty() ? "" : text2 + text3;
   }

   private void fillRect(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, int var6) {
      if (this.skijaCanvas != null && !(var4 <= 0.0F) && !(var5 <= 0.0F) && (var6 >>> 24 & 0xFF) != 0) {
         SkijaUi.fill(this.skijaCanvas, var2, var3, var4, var5, var6);
      }
   }

   private void roundedRect(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (this.skijaCanvas != null && !(var4 <= 0.0F) && !(var5 <= 0.0F) && (var7 >>> 24 & 0xFF) != 0) {
         SkijaUi.rounded(
            this.skijaCanvas,
            var2,
            var3,
            var4,
            var5,
            Math.max(0.0F, Math.min(var6, Math.min(var4, var5) * 0.5F)),
            var7
         );
      }
   }

   private void horizontalGradient(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, float var6, int var7, int var8) {
      if (this.skijaCanvas != null && !(var4 <= 0.0F) && !(var5 <= 0.0F)) {
         float var9 = Math.max(0.0F, Math.min(var6, Math.min(var4, var5) * 0.5F));

         try {
            Shader shader = Shader.makeLinearGradient(var2, var3, var2 + var4, var3, new int[]{var7, var8});

            try {
               AA_PAINT.setMode(PaintMode.FILL).setShader(shader).setColor(-1).setAlpha(255);
               this.skijaCanvas.drawRRect(RRect.makeXYWH(var2, var3, var4, var5, var9), AA_PAINT);
            } catch (Throwable error2) {
               if (shader != null) {
                  try {
                     shader.close();
                  } catch (Throwable error) {
                     error2.addSuppressed(error);
                  }
               }

               throw error2;
            }

            if (shader != null) {
               shader.close();
            }
         } finally {
            AA_PAINT.setShader(null);
         }
      }
   }

   private void roundedOutline(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (this.skijaCanvas != null && !(var4 <= 0.0F) && !(var5 <= 0.0F) && !(var7 <= 0.0F)) {
         float var9 = var7 * 0.5F;
         float var10 = Math.max(0.0F, var4 - var7);
         float var11 = Math.max(0.0F, var5 - var7);
         if (!(var10 <= 0.0F) && !(var11 <= 0.0F)) {
            float var12 = Math.max(0.0F, Math.min(var6 - var9, Math.min(var10, var11) * 0.5F));
            AA_PAINT.setShader(null).setMode(PaintMode.STROKE).setStrokeWidth(var7).setColor(var8).setAlpha(255);
            this.skijaCanvas.drawRRect(RRect.makeXYWH(var2 + var9, var3 + var9, var10, var11, var12), AA_PAINT);
            AA_PAINT.setMode(PaintMode.FILL);
         }
      }
   }

   private void drawShadow(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (this.skijaCanvas != null && !(var4 <= 0.0F) && !(var5 <= 0.0F)) {
         float var9 = Math.max(0.1F, var7 * 0.5F);
         float var10 = Math.max(0.0F, Math.min(var6, Math.min(var4, var5) * 0.5F));

         try {
            ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(0.0F, 0.0F, var9, var9, var8);

            try {
               AA_PAINT.setMode(PaintMode.FILL).setShader(null).setMaskFilter(null).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
               this.skijaCanvas.drawRRect(RRect.makeXYWH(var2, var3, var4, var5, var10), AA_PAINT);
            } catch (Throwable error) {
               if (imageFilter != null) {
                  try {
                     imageFilter.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (imageFilter != null) {
               imageFilter.close();
            }
         } finally {
            AA_PAINT.setImageFilter(null).setAlpha(255);
         }
      }
   }

   private static int withAlpha(int var0, float var1) {
      int var2 = Mth.clamp(Math.round((var0 >>> 24 & 0xFF) * Mth.clamp(var1, 0.0F, 1.0F)), 0, 255);
      return var2 << 24 | var0 & 16777215;
   }

   private static int mixColor(int var0, int var1, float var2) {
      float var3 = Mth.clamp(var2, 0.0F, 1.0F);
      int var4 = Math.round((var0 >>> 24 & 0xFF) + ((var1 >>> 24 & 0xFF) - (var0 >>> 24 & 0xFF)) * var3);
      int var5 = Math.round((var0 >>> 16 & 0xFF) + ((var1 >>> 16 & 0xFF) - (var0 >>> 16 & 0xFF)) * var3);
      int var6 = Math.round((var0 >>> 8 & 0xFF) + ((var1 >>> 8 & 0xFF) - (var0 >>> 8 & 0xFF)) * var3);
      int var7 = Math.round((var0 & 0xFF) + ((var1 & 0xFF) - (var0 & 0xFF)) * var3);
      return var4 << 24 | var5 << 16 | var6 << 8 | var7;
   }

   private static float easeOutSine(float var0) {
      return (float)Math.sin(
         Mth.clamp(var0, 0.0F, 1.0F)
            * 3.141592653589793
            * 0.5
      );
   }

   @Override
   public int editorColor() {
      if (this.style.is(TargetHud.Style.Setsuna)) {
         return this.borderColor.argb();
      } else {
         return this.style.is(TargetHud.Style.Novoline) ? this.novolineAccent.argb() : this.myauAccent(0L);
      }
   }

   @Override
   public String getInfo() {
      return this.style.get().name();
   }

   private void targetPanel(GuiGraphicsExtractor graphics, float var2, float var3, float var4, float var5, float var6, int var7) {
      if (MenuThemes.isPrism() && this.skijaCanvas != null) {
         PrismSurfaces.hud(this.skijaCanvas, var2, var3, var4, var5, var6, var7);
      } else {
         this.roundedRect(graphics, var2, var3, var4, var5, var6, var7);
      }
   }

   private record Bounds(float width, float height) {
   }

   public enum ColorMode {
      Sync,
      Custom,
      Health,
      Astolfo;
   }

   private record FrameState(
      LivingEntity target,
      float x,
      float y,
      float width,
      float height,
      float scale,
      float animation,
      float maximum,
      List<TargetHud.TextureHole> textureHoles,
      long createdAtNs
   ) {
   }

   public enum HealthDetection {
      Hoplite,
      Other;
   }

   public enum Style {
      Setsuna,
      Default,
      ModelPreview,
      Novoline;
   }

   private record TextureHole(float x, float y, float width, float height) {
   }
}
