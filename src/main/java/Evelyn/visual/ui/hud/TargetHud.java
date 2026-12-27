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
         float easeOutSine2 = easeOutSine(this.visibilityProgress);
         if (target2 != null && !(easeOutSine2 <= 0.01F)) {
            float maximumHealth;
            if (target == target2) {
               float displayHealth = this.getDisplayHealth(target2);
               maximumHealth = Math.max(
                  1.0F, Math.max(target2.getMaxHealth() + Math.max(0.0F, target2.getAbsorptionAmount()), displayHealth)
               );
               this.lastKnownMaximum = maximumHealth;
               float deltaSeconds = vanillaHudRenderEvent.deltaTracker() == null
                  ? 0.05F
                  : vanillaHudRenderEvent.deltaTracker().getGameTimeDeltaTicks() / 20.0F;
               this.updateAnimatedHealth(target2, displayHealth, maximumHealth, Mth.clamp(deltaSeconds, 0.0F, 0.1F));
            } else {
               maximumHealth = Math.max(1.0F, this.lastKnownMaximum);
               this.displayedHealth = Mth.clamp(this.displayedHealth, 0.0F, maximumHealth);
               this.delayedHealth = Mth.clamp(this.delayedHealth, 0.0F, maximumHealth);
            }

            float scaleValue = this.scale.get().floatValue();
            TargetHud.Bounds bounds = this.measuredBounds(scaleValue);
            float renderWidth = Math.min(bounds.width(), Math.max(4.0F, vanillaHudRenderEvent.width() - 12.0F));
            float renderHeight = Math.min(bounds.height(), Math.max(4.0F, vanillaHudRenderEvent.height() - 12.0F));
            float panelX = this.renderX(vanillaHudRenderEvent.width(), renderWidth);
            float panelY = this.renderY(vanillaHudRenderEvent.height(), renderHeight);
            this.updateBounds(renderWidth, renderHeight);
            if (this.style.is(TargetHud.Style.Novoline)) {
               this.renderNovolineNative(vanillaHudRenderEvent.graphics(), target2, panelX, panelY, renderWidth, renderHeight, scaleValue, easeOutSine2, maximumHealth);
               this.frameState = null;
            } else {
               ArrayList list = new ArrayList();
               this.collectingTextureHoles = list;

               try {
                  if (this.style.is(TargetHud.Style.Setsuna)) {
                     this.renderSetsuna(vanillaHudRenderEvent.graphics(), target2, panelX, panelY, renderWidth, renderHeight, scaleValue, easeOutSine2, maximumHealth);
                  } else {
                     this.renderMyau(vanillaHudRenderEvent.graphics(), target2, panelX, panelY, renderWidth, renderHeight, scaleValue, easeOutSine2, maximumHealth);
                  }
               } finally {
                  this.collectingTextureHoles = null;
               }

               this.frameState = new TargetHud.FrameState(target2, panelX, panelY, renderWidth, renderHeight, scaleValue, easeOutSine2, maximumHealth, List.copyOf(list), System.nanoTime());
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
         int opacityAlpha2 = this.opacityAlpha();
         int saveCount = opacityAlpha2 >= 255 ? canvas2.save() : canvas2.saveLayerAlpha(null, Math.max(0, opacityAlpha2));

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
            canvas2.restoreToCount(saveCount);
         }
      }
   }

   @Override
   protected boolean usesSharedOpacityLayer() {
      return false;
   }

   public void renderPreview(Canvas canvas2, float x, float y, float width2, float height2) {
      if (canvas2 != null && !(width2 <= 1.0F) && !(height2 <= 1.0F)) {
         LocalPlayer player2 = this.mc.player;
         Canvas canvas = this.skijaCanvas;
         float displayedHealth2 = this.displayedHealth;
         float delayedHealth2 = this.delayedHealth;
         float lastKnownMaximum2 = this.lastKnownMaximum;
         int saveCount = this.opacityAlpha() >= 255 ? canvas2.save() : canvas2.saveLayerAlpha(null, Math.max(0, this.opacityAlpha()));

         try {
            this.skijaCanvas = canvas2;
            if (player2 == null) {
               float placeholderWidth = Math.min(width2, 150.0F);
               float placeholderHeight = Math.min(height2, 48.0F);
               float placeholderX = x + (width2 - placeholderWidth) * 0.5F;
               float placeholderY = y + (height2 - placeholderHeight) * 0.5F;
               this.roundedRect(null, placeholderX, placeholderY, placeholderWidth, placeholderHeight, 7.0F, -434630876);
               String text2 = "Target HUD";
               this.drawText(
                  null,
                  text2,
                  placeholderX + (placeholderWidth - this.textWidth(text2, 0.58F)) * 0.5F,
                  placeholderY + (placeholderHeight - this.textHeight(0.58F)) * 0.5F,
                  0.58F,
                  this.textColor.argb(),
                  false
               );
               return;
            }

            float maximumHealth = Math.max(1.0F, player2.getMaxHealth() + Math.max(0.0F, player2.getAbsorptionAmount()));
            this.displayedHealth = maximumHealth * 0.72F;
            this.delayedHealth = maximumHealth * 0.84F;
            this.lastKnownMaximum = maximumHealth;
            TargetHud.Bounds bounds = this.measuredBounds(1.0F);
            float previewScale = Math.min(width2 / bounds.width(), height2 / bounds.height());
            previewScale = Math.max(0.05F, previewScale);
            float scaledPanelWidth = bounds.width() * previewScale;
            float scaledPanelHeight = bounds.height() * previewScale;
            float panelX = x + (width2 - scaledPanelWidth) * 0.5F;
            float panelY = y + (height2 - scaledPanelHeight) * 0.5F;
            if (this.style.is(TargetHud.Style.Setsuna)) {
               this.renderSetsuna(null, player2, panelX, panelY, scaledPanelWidth, scaledPanelHeight, previewScale, 1.0F, maximumHealth);
            } else {
               this.renderMyau(null, player2, panelX, panelY, scaledPanelWidth, scaledPanelHeight, previewScale, 1.0F, maximumHealth);
               if (this.style.is(TargetHud.Style.Novoline)) {
                  float nameX = panelX + 69.0F * previewScale;
                  this.drawText(
                     null,
                     this.fitText(
                        player2.getName().getString(),
                        0.62F * previewScale,
                        Math.max(1.0F, scaledPanelWidth - 74.0F * previewScale)
                     ),
                     nameX,
                     panelY + 4.0F * previewScale,
                     0.62F * previewScale,
                     this.textColor.argb(),
                     false
                  );
                  String text = String.format(Locale.ROOT, "%.1f", this.displayedHealth);
                  this.drawText(
                     null,
                     text,
                     nameX,
                     panelY + 49.0F * previewScale,
                     0.48F * previewScale,
                     this.textColor.argb(),
                     false
                  );
                  this.drawText(
                     null,
                     "♥",
                     nameX + this.textWidth(text, 0.48F * previewScale) + 3.0F * previewScale,
                     panelY + 49.0F * previewScale,
                     0.48F * previewScale,
                     this.novolineAccent.argb(),
                     false
                  );
               }
            }
         } finally {
            this.skijaCanvas = canvas;
            this.displayedHealth = displayedHealth2;
            this.delayedHealth = delayedHealth2;
            this.lastKnownMaximum = lastKnownMaximum2;
            canvas2.restoreToCount(saveCount);
         }
      }
   }

   private TargetHud.Bounds measuredBounds(float uiScale) {
      if (this.style.is(TargetHud.Style.ModelPreview)) {
         return new TargetHud.Bounds(150.0F * uiScale, 32.0F * uiScale);
      } else {
         return this.style.is(TargetHud.Style.Novoline)
            ? new TargetHud.Bounds(184.0F * uiScale, 69.0F * uiScale)
            : new TargetHud.Bounds(this.panelWidth.get().floatValue() * uiScale, this.panelHeight.get().floatValue() * uiScale);
      }
   }

   private void renderSetsuna(GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float width, float height, float uiScale, float progress, float maximumHealth) {
      float centerX = x + width * 0.5F;
      float centerY = y + height * 0.5F;
      float animatedX = Mth.lerp(progress, centerX, x);
      float animatedY = Mth.lerp(progress, centerY, y);
      float animatedWidth = width * progress;
      float animatedHeight = height * progress;
      float radiusValue = this.radius.get().floatValue() * uiScale * progress;
      if (this.drawShadow.get()) {
         this.drawShadow(graphics, animatedX, animatedY, animatedWidth, animatedHeight, radiusValue, this.shadowBlur.get().floatValue() * progress, withAlpha(this.shadowColor.argb(), progress));
      }

      if (!this.drawCustomBackground(animatedX, animatedY, animatedWidth, animatedHeight, radiusValue, progress)) {
         this.targetPanel(graphics, animatedX, animatedY, animatedWidth, animatedHeight, radiusValue, withAlpha(this.backgroundColor.argb(), progress));
      }

      float padding = 8.0F * uiScale;
      float avatarSize = Math.min(44.0F * uiScale, Math.max(4.0F, height - padding * 2.0F));
      float avatarX = x + padding;
      float avatarY = y + (height - avatarSize) * 0.5F;
      float animatedAvatarX = Mth.lerp(progress, centerX, avatarX);
      float animatedAvatarY = Mth.lerp(progress, centerY, avatarY);
      float animatedAvatarSize = avatarSize * progress;
      this.roundedRect(graphics, animatedAvatarX, animatedAvatarY, animatedAvatarSize, animatedAvatarSize, 8.0F * uiScale * progress, withAlpha(-602139090, progress));
      this.drawHead(graphics, target, animatedAvatarX, animatedAvatarY, animatedAvatarSize, progress);
      ItemStack stack = target instanceof Player targetPlayer ? targetPlayer.getItemBySlot(EquipmentSlot.CHEST) : ItemStack.EMPTY;
      if (this.showChestBadge.get() && !stack.isEmpty()) {
         float badgeSize = 18.0F * uiScale * progress;
         float badgeX = animatedAvatarX - badgeSize * 0.3F;
         float badgeY = animatedAvatarY + animatedAvatarSize - badgeSize - 2.0F * uiScale * progress;
         this.roundedRect(
            graphics, badgeX - 2.0F * progress, badgeY - 2.0F * progress, badgeSize + 4.0F * progress, badgeSize + 4.0F * progress, 5.0F * uiScale * progress, withAlpha(-350480850, progress)
         );
         this.drawItem(graphics, stack, badgeX, badgeY, badgeSize / 16.0F, withAlpha(-350480850, progress));
      }

      float rightColumnWidth = 82.0F * uiScale;
      float contentRight = x + width - padding - rightColumnWidth;
      float contentLeft = avatarX + avatarSize + padding;
      float contentWidth = Math.max(20.0F, contentRight - 6.0F * uiScale - contentLeft);
      float nameFontSize = 0.72F * uiScale;
      float smallFontSize = 0.5F * uiScale;
      float healthFontSize = 0.55F * uiScale;
      float nameTextHeight = this.textHeight(nameFontSize);
      float heartsRowHeight = 8.0F * uiScale;
      float healthBarHeightValue = this.healthBarHeight.get().floatValue() * uiScale;
      float rowSpacing = 4.0F * uiScale;
      float blockHeight = nameTextHeight + rowSpacing + heartsRowHeight + rowSpacing + healthBarHeightValue;
      float blockY = y + (height - blockHeight) * 0.5F;
      float nameRowY = blockY;
      float heartsRowY = nameRowY + nameTextHeight + rowSpacing;
      float barRowY = heartsRowY + heartsRowHeight + rowSpacing;
      float animatedContentX = Mth.lerp(progress, centerX, contentLeft);
      float animatedNameRowY = Mth.lerp(progress, centerY, nameRowY);
      float animatedHeartsRowY = Mth.lerp(progress, centerY, heartsRowY);
      float animatedBarRowY = Mth.lerp(progress, centerY, barRowY);
      float animatedContentWidth = contentWidth * progress;
      float animatedNameFontSize = nameFontSize * progress;
      float animatedSmallFontSize = smallFontSize * progress;
      float animatedHealthFontSize = healthFontSize * progress;
      float animatedBarHeight = healthBarHeightValue * progress;
      float healthBarRadiusValue = this.healthBarRadius.get().floatValue() * uiScale * progress;
      String text5 = this.fitText(target.getName().getString(), animatedNameFontSize, Math.max(1.0F, animatedContentWidth - 4.0F));
      this.drawText(graphics, text5, animatedContentX, animatedNameRowY, animatedNameFontSize, withAlpha(this.textColor.argb(), progress), false);
      if (this.showHearts.get()) {
         this.drawHearts(graphics, animatedContentX, animatedHeartsRowY, animatedContentWidth, heartsRowHeight * progress, progress);
      }

      float currentHealthRatio = this.healthRatio(maximumHealth);
      float delayedHealthRatio = Mth.clamp(this.delayedHealth / Math.max(1.0F, maximumHealth), 0.0F, 1.0F);
      this.roundedRect(graphics, animatedContentX, animatedBarRowY, animatedContentWidth, animatedBarHeight, healthBarRadiusValue, withAlpha(-601481668, progress));
      if (this.delayBar.get() && this.delayedHealth > this.displayedHealth) {
         this.roundedRect(graphics, animatedContentX, animatedBarRowY, animatedContentWidth * delayedHealthRatio, animatedBarHeight, healthBarRadiusValue, withAlpha(this.delayBarColor.argb(), progress));
      }

      this.horizontalGradient(graphics, animatedContentX, animatedBarRowY, animatedContentWidth * currentHealthRatio, animatedBarHeight, healthBarRadiusValue, withAlpha(this.accentStart.argb(), progress), withAlpha(this.accentEnd.argb(), progress));
      String text2 = String.format(Locale.ROOT, "%.1f", this.displayedHealth);
      String text3 = String.format(Locale.ROOT, " / %.1f", maximumHealth);
      float healthTextWidth = this.textWidth(text2, animatedHealthFontSize);
      float maxTextWidth = this.textWidth(text3, animatedHealthFontSize);
      float healthTextX = animatedContentX + (animatedContentWidth - healthTextWidth - maxTextWidth) * 0.5F;
      float healthTextY = animatedBarRowY + (animatedBarHeight - this.textHeight(animatedHealthFontSize)) * 0.5F;
      this.drawText(graphics, text2, healthTextX, healthTextY, animatedHealthFontSize, withAlpha(this.textColor.argb(), progress), false);
      this.drawText(graphics, text3, healthTextX + healthTextWidth, healthTextY, animatedHealthFontSize, withAlpha(this.mutedTextColor.argb(), progress), false);
      float animatedRightX = Mth.lerp(progress, centerX, contentRight);
      float animatedRightWidth = rightColumnWidth * progress;
      if (this.showDistance.get()) {
         String text4 = String.format(Locale.ROOT, "Distance: %.1fm", this.mc.player.distanceTo(target));
         this.drawText(
            graphics,
            text4,
            animatedRightX + animatedRightWidth - this.textWidth(text4, animatedSmallFontSize),
            animatedNameRowY + this.textHeight(animatedNameFontSize) - this.textHeight(animatedSmallFontSize),
            animatedSmallFontSize,
            withAlpha(this.mutedTextColor.argb(), progress),
            false
         );
      }

      if (this.showPing.get()) {
         int pingMs = this.ping(target);
         String text = pingMs < 0 ? "-ms" : pingMs + "ms";
         int latencyColor = this.pingColor(pingMs);
         float signalSize = 12.0F * uiScale * progress;
         float pingTextWidth = this.textWidth(text, animatedSmallFontSize);
         float pingTextX = animatedRightX + animatedRightWidth - pingTextWidth;
         float signalY = animatedHeartsRowY + (heartsRowHeight * progress - signalSize) * 0.5F;
         this.drawSignal(graphics, pingTextX - signalSize - 4.0F * uiScale * progress, signalY, signalSize, pingMs, latencyColor, progress);
         this.drawText(graphics, text, pingTextX, animatedHeartsRowY + (heartsRowHeight * progress - this.textHeight(animatedSmallFontSize)) * 0.5F, animatedSmallFontSize, withAlpha(latencyColor, progress), false);
      }

      if (this.showEquipment.get()) {
         this.drawEquipment(graphics, target, animatedRightX, animatedBarRowY + (animatedBarHeight - 16.0F * uiScale * progress) * 0.5F, animatedRightWidth, 16.0F * uiScale * progress, withAlpha(-602139090, progress));
      }

      if (this.neonBorder.get()) {
         this.roundedOutline(
            graphics, animatedX, animatedY, animatedWidth, animatedHeight, radiusValue, this.borderThickness.get().floatValue() * uiScale * progress, withAlpha(this.borderColor.argb(), progress)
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

            long fileSize = Files.size(path3);
            if (fileSize <= 0L || fileSize > 25165824L) {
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
         } catch (IOException | RuntimeException error3) {
            Setsuna.LOGGER.warn("Unable to import Target HUD background {}", path3, error3);
            showBackgroundError(error3.getMessage());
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

   private boolean drawCustomBackground(float x, float y, float destWidth, float destHeight, float cornerRadius, float alphaMultiplier) {
      if (this.skijaCanvas != null && !(destWidth <= 0.0F) && !(destHeight <= 0.0F)) {
         Image image = this.customBackground();
         if (image == null) {
            return false;
         }

         float width = image.getWidth();
         float height = image.getHeight();
         float targetAspect = destWidth / destHeight;
         float imageAspect = width / height;
         float drawWidth = width;
         float drawHeight = height;
         if (targetAspect > imageAspect) {
            drawHeight = width / targetAspect;
         } else {
            drawWidth = height * targetAspect;
         }

         float offsetX = (width - drawWidth) * 0.5F;
         float offsetY = (height - drawHeight) * 0.5F;
         float clampedRadius = Math.max(0.0F, Math.min(cornerRadius, Math.min(destWidth, destHeight) * 0.5F));
         this.skijaCanvas.save();

         try {
            this.skijaCanvas.clipRRect(RRect.makeXYWH(x, y, destWidth, destHeight, clampedRadius), ClipMode.INTERSECT, true);
            AA_PAINT.setMode(PaintMode.FILL)
               .setShader(null)
               .setImageFilter(null)
               .setColor(-1)
               .setAlpha(Math.round(255.0F * alphaMultiplier * this.imageOpacity.get().intValue() / 100.0F));
            this.skijaCanvas
               .drawImageRect(image, Rect.makeXYWH(offsetX, offsetY, drawWidth, drawHeight), Rect.makeXYWH(x, y, destWidth, destHeight), SamplingMode.MITCHELL, AA_PAINT, true);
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
            } catch (IOException | RuntimeException error) {
               Setsuna.LOGGER.warn("Unable to load Target HUD background {}", path, error);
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
            int imageWidth = imageReader.getWidth(0);
            int imageHeight = imageReader.getHeight(0);
            if (imageWidth <= 0 || imageHeight <= 0 || (long)imageWidth * imageHeight > 32000000L) {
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

   private void renderMyau(GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float width, float height, float uiScale, float progress, float maximumHealth) {
      int accentColor = this.myauAccent(0L);
      if (this.legacyShadow.get()) {
         float style2 = this.style.is(TargetHud.Style.Novoline) ? 0.0F : 8.0F * uiScale;
         this.drawShadow(
            graphics,
            x,
            y,
            width,
            height,
            style2,
            Math.max(2.0F, this.shadowBlur.get().floatValue() * 0.55F),
            withAlpha(this.shadowColor.argb(), progress)
         );
      }

      switch ((TargetHud.Style)this.style.get()) {
         case Default:
            this.renderDefault(graphics, target, x, y, width, height, uiScale, progress, maximumHealth, accentColor);
            break;
         case ModelPreview:
            this.renderModelPreview(graphics, target, x, y, width, height, uiScale, progress, maximumHealth);
            break;
         case Novoline:
            this.renderNovoline(graphics, target, x, y, width, height, uiScale, progress, maximumHealth);
      }
   }

   private void renderDefault(
      GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float width, float height, float uiScale, float progress, float maximumHealth, int accentColor
   ) {
      float cornerRadius = 6.0F * uiScale;
      this.targetPanel(graphics, x, y, width, height, cornerRadius, this.legacyBackground(0, progress));
      float padding = 6.0F * uiScale;
      float headSize = height - padding * 2.0F;
      this.drawHead(graphics, target, x + padding, y + padding, headSize, progress);
      float contentX = x + padding + headSize + padding;
      float nameFontSize = 0.62F * uiScale;
      this.drawText(graphics, target.getName().getString(), contentX, y + padding, nameFontSize, withAlpha(-1, progress), false);
      float healthFraction = this.healthRatio(maximumHealth);
      float barY = y + height - padding - 6.0F * uiScale;
      float contentWidth = Math.max(2.0F, width - (contentX - x) - padding);
      this.roundedRect(graphics, contentX, barY, contentWidth, 6.0F * uiScale, 3.0F * uiScale, withAlpha(2013265920, progress));
      this.roundedRect(graphics, contentX, barY, Math.max(2.0F, contentWidth * healthFraction), 6.0F * uiScale, 3.0F * uiScale, withAlpha(healthColor(healthFraction), progress));
      this.drawText(
         graphics,
         String.format(Locale.ROOT, "%.1f❤", this.displayedHealth),
         contentX,
         y + padding + this.textHeight(nameFontSize) + 2.0F * uiScale,
         0.5F * uiScale,
         withAlpha(accentColor, progress),
         false
      );
      if (this.outline.get()) {
         this.roundedOutline(graphics, x, y, width, height, cornerRadius, 1.5F * uiScale, withAlpha(accentColor, progress));
      }
   }

   private void renderModelPreview(
      GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float width, float height, float uiScale, float progress, float maximumHealth
   ) {
      float cornerRadius = 4.0F * uiScale;
      this.targetPanel(graphics, x, y, width, height, cornerRadius, this.legacyBackground(1183766, progress));
      this.fillRect(graphics, x, y, Math.min(2.0F * uiScale, width), height, withAlpha(this.myauAccent(0L), progress));
      float padding = 3.0F * uiScale;
      float avatarSize = Math.min(24.0F * uiScale, Math.max(4.0F, height - padding * 2.0F));
      float avatarX = x + 2.0F * uiScale + padding;
      float avatarY = y + (height - avatarSize) * 0.5F;
      boolean instance = target instanceof Player;
      float contentX = instance ? avatarX + avatarSize + 4.0F * uiScale : avatarX;
      float contentRight = x + width - padding;
      if (instance) {
         this.drawHead(graphics, target, avatarX, avatarY, avatarSize, progress);
      }

      float distanceFontSize = 0.45F * uiScale;
      String text2 = String.format(Locale.ROOT, "%.1fm", this.mc.player.distanceTo(target));
      float showDistance2 = this.showDistance.get() ? this.textWidth(text2, distanceFontSize) : 0.0F;
      float nameMaxWidth = Math.max(1.0F, contentRight - contentX - showDistance2 - (this.showDistance.get() ? 3.0F * uiScale : 0.0F));
      String text3 = this.fitText(target.getName().getString(), 0.55F * uiScale, nameMaxWidth);
      this.drawText(graphics, text3, contentX, y + 3.0F * uiScale, 0.55F * uiScale, withAlpha(this.textColor.argb(), progress), false);
      if (this.showDistance.get()) {
         this.drawText(graphics, text2, contentRight - showDistance2, y + 3.0F * uiScale, distanceFontSize, withAlpha(this.mutedTextColor.argb(), progress), false);
      }

      String text = String.format(Locale.ROOT, "HP: %.1f/%.1f", this.displayedHealth, maximumHealth);
      this.drawText(graphics, text, contentX, y + 14.0F * uiScale, 0.42F * uiScale, withAlpha(healthColor(this.healthRatio(maximumHealth)), progress), false);
      float barX = contentX;
      float barY = y + height - 7.0F * uiScale;
      float barWidth = Math.max(2.0F, contentRight - barX);
      float healthFraction = this.healthRatio(maximumHealth);
      this.roundedRect(graphics, barX, barY, barWidth, 4.0F * uiScale, 2.0F * uiScale, withAlpha(-2143009724, progress));
      this.roundedRect(graphics, barX, barY, Math.max(2.0F, barWidth * healthFraction), 4.0F * uiScale, 2.0F * uiScale, withAlpha(healthColor(healthFraction), progress));
      if (this.outline.get()) {
         this.roundedOutline(graphics, x, y, width, height, cornerRadius, 1.0F * uiScale, withAlpha(this.myauAccent(0L), progress));
      }
   }

   private void renderNovolineNative(
      GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float hudWidth, float hudHeight, float uiScale, float progress, float maximumHealth
   ) {
      SkijaRenderer.renderMainTarget(
         canvas -> {
            int saveCount = this.opacityAlpha() >= 255 ? canvas.save() : canvas.saveLayerAlpha(null, Math.max(0, this.opacityAlpha()));
            this.skijaCanvas = canvas;

            try {
               if (this.legacyShadow.get()) {
                  this.drawShadow(
                     null,
                     x,
                     y,
                     hudWidth,
                     hudHeight,
                     0.0F,
                     Math.max(2.0F, this.shadowBlur.get().floatValue() * 0.55F),
                     withAlpha(this.shadowColor.argb(), progress)
                  );
               }

               this.renderNovoline(null, target, x, y, hudWidth, hudHeight, uiScale, progress, maximumHealth);
            } finally {
               this.skijaCanvas = null;
               canvas.restoreToCount(saveCount);
            }
         }
      );
      String text3 = this.fitMinecraftText(target.getName().getString(), 88);
      String text2 = String.format(Locale.ROOT, "%.1f", this.displayedHealth);
      int textArgb = this.applyOpacity(withAlpha(this.textColor.argb(), progress));
      int accentArgb = this.applyOpacity(withAlpha(this.novolineAccent.argb(), progress));
      graphics.pose().pushMatrix();
      graphics.pose().translate(x, y);
      graphics.pose().scale(uiScale, uiScale);
      graphics.pose().pushMatrix();
      graphics.pose().translate(69.0F, 3.0F);
      graphics.pose().scale(1.25F, 1.25F);
      graphics.text(this.mc.font, text3, 0, 0, textArgb, true);
      graphics.pose().popMatrix();
      graphics.text(this.mc.font, text2, 69, 50, textArgb, true);
      graphics.text(this.mc.font, "♥", 72 + this.mc.font.width(text2), 50, accentArgb, true);
      graphics.pose().popMatrix();
   }

   private void renderNovoline(GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float width, float height, float uiScale, float progress, float maximumHealth) {
      int withAlpha2 = withAlpha(this.novolineAccent.argb(), progress);
      int withAlpha3 = withAlpha(this.novolineBackground.argb(), progress);
      if (MenuThemes.isPrism()) {
         this.targetPanel(graphics, x, y, width, height, 2.0F * uiScale, withAlpha3);
      } else {
         this.fillRect(graphics, x, y, width, height, withAlpha(-15658220, progress));
         this.fillRect(graphics, x + uiScale, y + uiScale, Math.max(1.0F, width - 2.0F * uiScale), Math.max(1.0F, height - 2.0F * uiScale), withAlpha3);
      }

      this.fillRect(graphics, x + uiScale, y + uiScale, Math.max(1.0F, width - 2.0F * uiScale), uiScale, withAlpha(-13354693, progress * 0.72F));
      float avatarX = x + uiScale;
      float avatarY = y + 3.0F * uiScale;
      float avatarSize = 64.0F * uiScale;
      this.fillRect(graphics, avatarX, avatarY, avatarSize, avatarSize, withAlpha(-16250615, progress));
      this.drawHead(graphics, target, avatarX + uiScale, avatarY + uiScale, 62.0F * uiScale, progress, 0.0F);
      this.fillRect(graphics, x + 65.0F * uiScale, y + 2.0F * uiScale, 2.0F * uiScale, Math.max(1.0F, height - 4.0F * uiScale), withAlpha(-15592427, progress));
      float contentX = x + 69.0F * uiScale;
      float contentRight = x + width - 4.0F * uiScale;
      float barWidth = Math.max(2.0F, contentRight - contentX);
      float barY = y + 30.0F * uiScale;
      float barHeight = 13.0F * uiScale;
      this.fillRect(graphics, contentX, barY, barWidth, barHeight, withAlpha(-12498869, progress));
      float barInnerY = barY + uiScale;
      float barInnerHeight = Math.max(1.0F, barHeight - 2.0F * uiScale);
      float delayedHealthFraction = Mth.clamp(this.delayedHealth / Math.max(1.0F, maximumHealth), 0.0F, 1.0F);
      float healthFraction = this.healthRatio(maximumHealth);
      if (delayedHealthFraction > healthFraction) {
         this.fillRect(graphics, contentX, barInnerY, barWidth * delayedHealthFraction, barInnerHeight, withAlpha(mixColor(this.novolineAccent.argb(), -1, 0.45F), progress * 0.7F));
      }

      this.fillRect(graphics, contentX, barInnerY, barWidth * healthFraction, barInnerHeight, withAlpha2);
   }

   private void drawHead(GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float size, float alpha) {
      this.drawHead(graphics, target, x, y, size, alpha, Math.min(8.0F, size * 0.18F));
   }

   private void drawHead(GuiGraphicsExtractor graphics, LivingEntity target, float x, float y, float size, float alpha, float cornerRadius) {
      if (this.skijaCanvas != null) {
         Identifier id = this.resolveSkinTexture(target);
         if (id != null) {
            try (SkijaRenderer.BorrowedImage borrowedImage = SkijaRenderer.borrowTexture(id)) {
               if (borrowedImage != null) {
                  float width = borrowedImage.image().getWidth();
                  float height = borrowedImage.image().getHeight();
                  Rect rect = Rect.makeXYWH(x, y, size, size);
                  float clampedRadius = Math.max(0.0F, Math.min(cornerRadius, size * 0.5F));
                  this.skijaCanvas.save();

                  try {
                     this.skijaCanvas.clipRRect(RRect.makeXYWH(x, y, size, size, clampedRadius), ClipMode.INTERSECT, true);
                     AA_PAINT.setMode(PaintMode.FILL).setShader(null).setColor(-1).setAlpha(Math.round(alpha * 255.0F));
                     this.drawSkinLayer(borrowedImage, rect, width, height, 8.0F, 8.0F);
                     this.drawSkinLayer(borrowedImage, rect, width, height, 40.0F, 8.0F);
                     return;
                  } finally {
                     AA_PAINT.setAlpha(255);
                     this.skijaCanvas.restore();
                  }
               }
            } catch (Throwable error) {
            }
         }

         int style2 = this.style.is(TargetHud.Style.Novoline) ? this.novolineAccent.argb() : this.myauAccent(0L);
         this.roundedRect(
            null,
            x,
            y,
            size,
            size,
            Math.max(0.0F, Math.min(cornerRadius, size * 0.5F)),
            withAlpha(style2, alpha * 0.72F)
         );
         String text = target.getName().getString();
         String text2 = text.isBlank() ? "?" : text.substring(0, 1).toUpperCase(Locale.ROOT);
         float initialFontSize = Math.max(0.5F, size / 12.15F * 0.46F);
         this.drawText(
            null,
            text2,
            x + (size - this.textWidth(text2, initialFontSize)) * 0.5F,
            y + (size - this.textHeight(initialFontSize)) * 0.5F,
            initialFontSize,
            withAlpha(-1, alpha),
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

   private void drawSkinLayer(SkijaRenderer.BorrowedImage borrowedImage, Rect rect, float textureWidth, float textureHeight, float sourceX, float sourceY) {
      Rect rect2 = Rect.makeLTRB(
         sourceX / 64.0F * textureWidth,
         sourceY / 64.0F * textureHeight,
         (sourceX + 8.0F) / 64.0F * textureWidth,
         (sourceY + 8.0F) / 64.0F * textureHeight
      );
      this.skijaCanvas.drawImageRect(borrowedImage.image(), rect2, rect, SamplingMode.DEFAULT, AA_PAINT, true);
   }

   private void drawEquipment(GuiGraphicsExtractor graphics, LivingEntity target, float rightEdge, float y, float areaWidth, float iconSize, int color) {
      if (graphics != null && !(iconSize < 4.0F)) {
         this.equipment[0] = target.getMainHandItem();
         this.equipment[1] = target.getItemBySlot(EquipmentSlot.HEAD);
         this.equipment[2] = target.getItemBySlot(EquipmentSlot.CHEST);
         this.equipment[3] = target.getItemBySlot(EquipmentSlot.LEGS);
         this.equipment[4] = target.getItemBySlot(EquipmentSlot.FEET);
         float spacing = 2.0F;
         float count = this.equipment.length * iconSize + (this.equipment.length - 1) * spacing;
         float startX = rightEdge + areaWidth - count;
         float itemScale = iconSize / 16.0F;

         for (int index = 0; index < this.equipment.length; index++) {
            ItemStack stack = this.equipment[index];
            if (stack != null && !stack.isEmpty()) {
               this.drawItem(graphics, stack, startX + index * (iconSize + spacing), y, itemScale, color);
            }
         }
      }
   }

   private void drawItem(GuiGraphicsExtractor graphics, ItemStack stack, float x, float y, float itemScale, int fillColor) {
      if (graphics != null && stack != null && !stack.isEmpty() && !(itemScale <= 0.0F)) {
         float iconSize = 16.0F * itemScale;
         if (this.collectingTextureHoles != null) {
            this.collectingTextureHoles.add(new TargetHud.TextureHole(x, y, iconSize, iconSize));
         }

         graphics.pose().pushMatrix();
         graphics.pose().translate(x, y);
         graphics.pose().scale(itemScale, itemScale);
         graphics.fill(0, 0, 16, 16, fillColor);
         graphics.item(stack, 0, 0);
         graphics.itemDecorations(this.mc.font, stack, 0, 0);
         graphics.pose().popMatrix();
      }
   }

   private void drawHearts(GuiGraphicsExtractor graphics, float x, float y, float maxWidth, float baseSize, float progress) {
      if (this.skijaCanvas != null) {
         byte heartCount = 10;
         float heartSize = Math.max(4.0F, baseSize);
         float heartGap = Math.max(1.0F, heartSize * 0.18F);
         float totalWidth = heartCount * heartSize + (heartCount - 1) * heartGap;
         if (totalWidth > maxWidth && totalWidth > 0.0F) {
            float fitScale = maxWidth / totalWidth;
            heartSize = Math.max(2.0F, heartSize * fitScale);
            heartGap = Math.max(0.5F, heartGap * fitScale);
         }

         int healthPoints = Math.round(Math.min(this.displayedHealth, 20.0F));
         int withAlpha2 = withAlpha(this.heartEmptyColor.argb(), progress);
         int withAlpha3 = withAlpha(this.heartColor.argb(), progress);

         for (int index = 0; index < heartCount; index++) {
            float heartX = x + index * (heartSize + heartGap);
            int consumedPoints = index * 2;
            SkijaUi.boldText(this.skijaCanvas, "♥", heartX, y, heartSize, withAlpha2, heartSize);
            int remainingPoints = healthPoints - consumedPoints;
            if (remainingPoints >= 2) {
               SkijaUi.boldText(this.skijaCanvas, "♥", heartX, y, heartSize, withAlpha3, heartSize);
            } else if (remainingPoints == 1) {
               this.skijaCanvas.save();
               this.skijaCanvas.clipRect(Rect.makeXYWH(heartX, y, heartSize * 0.5F, heartSize), ClipMode.INTERSECT, true);
               SkijaUi.boldText(this.skijaCanvas, "♥", heartX, y, heartSize, withAlpha3, heartSize);
               this.skijaCanvas.restore();
            }
         }
      }
   }

   private void drawSignal(GuiGraphicsExtractor graphics, float x, float y, float size, int pingMs, int color, float progress) {
      float barWidth = size / 4.5F;
      float barGap = size / 12.0F;
      int activeBars = pingMs < 0 ? 0 : (pingMs < 60 ? 4 : (pingMs < 120 ? 3 : (pingMs < 250 ? 2 : 1)));

      for (int index = 0; index < 4; index++) {
         float barHeight = size * (0.35F + index * 0.22F);
         int barColor = index < activeBars ? color : withAlpha(color, 0.25F);
         this.roundedRect(graphics, x + index * (barWidth + barGap), y + size - barHeight, barWidth, barHeight, barWidth * 0.35F, withAlpha(barColor, progress));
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
      long now = System.currentTimeMillis();
      if (this.lastVisibilityUpdateMs == 0L) {
         this.lastVisibilityUpdateMs = now;
      }

      float visibilityDelta = Mth.clamp(
         (float)(now - this.lastVisibilityUpdateMs) / 260.0F, 0.0F, 1.0F
      );
      this.lastVisibilityUpdateMs = now;
      if (target != null) {
         this.renderedTarget = target;
         this.visibilityProgress = Math.min(1.0F, this.visibilityProgress + visibilityDelta);
         return this.renderedTarget;
      } else if (this.renderedTarget == null) {
         this.visibilityProgress = 0.0F;
         return null;
      } else {
         this.visibilityProgress = Math.max(0.0F, this.visibilityProgress - visibilityDelta);
         if (this.visibilityProgress <= 0.01F) {
            this.renderedTarget = null;
            this.resetAnimatedState();
            return null;
         } else {
            return this.renderedTarget;
         }
      }
   }

   private void updateAnimatedHealth(LivingEntity target, float currentHealth, float maximumHealth, float deltaSeconds) {
      currentHealth = Mth.clamp(currentHealth, 0.0F, maximumHealth);
      int id = target.getId();
      if (id != this.lastTargetId) {
         this.lastTargetId = id;
         this.displayedHealth = currentHealth;
         this.delayedHealth = currentHealth;
         this.lastKnownHealth = currentHealth;
         this.lastKnownMaximum = maximumHealth;
         this.lastDamageTimeMs = 0L;
      } else {
         if (this.lastKnownHealth >= 0.0F && currentHealth < this.lastKnownHealth) {
            this.lastDamageTimeMs = System.currentTimeMillis();
         }

         float lerpFactor = Mth.clamp(deltaSeconds * 10.0F, 0.0F, 1.0F);
         this.displayedHealth = Mth.lerp(lerpFactor, this.displayedHealth, currentHealth);
         this.delayedHealth = this.updateDelayedHealth(currentHealth, deltaSeconds);
         this.lastKnownHealth = currentHealth;
         this.lastKnownMaximum = maximumHealth;
         this.displayedHealth = Mth.clamp(this.displayedHealth, 0.0F, maximumHealth);
         this.delayedHealth = Mth.clamp(this.delayedHealth, 0.0F, maximumHealth);
      }
   }

   private float updateDelayedHealth(float currentHealth, float deltaSeconds) {
      boolean isNovoline = this.style.is(TargetHud.Style.Novoline);
      if ((this.delayBar.get() || isNovoline) && !(currentHealth >= this.delayedHealth)) {
         long delayTimeValue = isNovoline ? 180L : this.delayTime.get().longValue();
         boolean waitEnabled = isNovoline || this.delayWait.get();
         if (waitEnabled && System.currentTimeMillis() - this.lastDamageTimeMs < delayTimeValue) {
            return this.delayedHealth;
         }

         float delaySpeedValue = isNovoline ? 3.2F : this.delaySpeed.get().floatValue() * 2.0F;
         float lerpFactor = Mth.clamp(deltaSeconds * delaySpeedValue, 0.0F, 1.0F);
         return Mth.lerp(lerpFactor, this.delayedHealth, currentHealth);
      } else {
         return currentHealth;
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

   private float healthRatio(float maximumHealth) {
      return Mth.clamp(this.displayedHealth / Math.max(1.0F, maximumHealth), 0.0F, 1.0F);
   }

   private float getDisplayHealth(LivingEntity target) {
      return HealthDetectionUtils.getHealth(target);
   }

   private int myauAccent(long timeOffsetMs) {
      return switch ((TargetHud.ColorMode)this.colorMode.get()) {
         case Sync -> UiTheme.accent();
         case Custom -> this.customColor.argb();
         case Health -> healthColor(this.healthRatio(this.lastKnownMaximum));
         case Astolfo -> {
            float now = (float)((System.currentTimeMillis() + timeOffsetMs) % 3000L) / 3000.0F;
            float hue = now > 0.5F ? 1.0F - now : now + 0.5F;
            yield 0xFF000000 | Color.HSBtoRGB(hue, 0.5F, 1.0F) & 16777215;
         }
      };
   }

   private int legacyBackground(int baseColor, float progress) {
      return this.legacyBackground(baseColor, progress, 1.0F);
   }

   private int legacyBackground(int baseColor, float progress, float alphaScale) {
      int backgroundAlphaValue = Mth.clamp(Math.round(this.backgroundAlpha.get().floatValue() * progress * alphaScale), 0, 255);
      return backgroundAlphaValue << 24 | baseColor & 16777215;
   }

   private static int healthColor(float health) {
      float clampedHealth = Mth.clamp(health, 0.0F, 1.0F);
      int red;
      int green;
      if (clampedHealth < 0.5F) {
         red = 255;
         green = Math.round(clampedHealth * 2.0F * 255.0F);
      } else {
         red = Math.round(
            (1.0F - (clampedHealth - 0.5F) * 2.0F)
               * 255.0F
         );
         green = 255;
      }

      return 0xFF000000 | red << 16 | green << 8;
   }

   private int ping(LivingEntity target) {
      if (target instanceof Player targetPlayer && this.mc.getConnection() != null) {
         PlayerInfo info = this.mc.getConnection().getPlayerInfo(targetPlayer.getUUID());
         return info == null ? -1 : info.getLatency();
      } else {
         return -1;
      }
   }

   private int pingColor(int pingMs) {
      if (pingMs < 0) {
         return this.mutedTextColor.argb();
      } else if (pingMs < 80) {
         return -428286836;
      } else {
         return pingMs < 200 ? -419709148 : -419925647;
      }
   }

   private void drawText(GuiGraphicsExtractor graphics, String text2, float x, float y, float fontSize, int color, boolean withShadow) {
      if (text2 != null && !text2.isEmpty() && !(fontSize <= 0.01F) && (color >>> 24 & 0xFF) != 0) {
         if (this.skijaCanvas != null) {
            float pixelFontSize = fontSize * 12.15F;
            float scaledTextHeight = this.textHeight(fontSize);
            if (withShadow) {
               int shadowAlpha = Math.max(1, (color >>> 24 & 0xFF) / 3);
               SkijaUi.text(this.skijaCanvas, text2, x + 0.55F, y + 0.55F, scaledTextHeight, shadowAlpha << 24, pixelFontSize);
            }

            SkijaUi.text(this.skijaCanvas, text2, x, y, scaledTextHeight, color, pixelFontSize);
         }
      }
   }

   private float textWidth(String text, float fontSize) {
      return SkijaUi.textWidth(text == null ? "" : text, fontSize * 12.15F);
   }

   private float textHeight(float fontSize) {
      return fontSize * 12.15F;
   }

   private String fitText(String text, float fontSize, float maxWidth) {
      String text2 = text == null ? "" : text;
      if (this.textWidth(text2, fontSize) <= maxWidth) {
         return text2;
      }

      String text3 = "...";

      while (!text2.isEmpty() && this.textWidth(text2 + text3, fontSize) > maxWidth) {
         text2 = text2.substring(0, text2.length() - 1);
      }

      return text2.isEmpty() ? "" : text2 + text3;
   }

   private String fitMinecraftText(String text, int maxWidth) {
      String text2 = text == null ? "" : text;
      if (this.mc.font.width(text2) <= maxWidth) {
         return text2;
      }

      String text3 = "...";

      while (!text2.isEmpty() && this.mc.font.width(text2 + text3) > maxWidth) {
         text2 = text2.substring(0, text2.length() - 1);
      }

      return text2.isEmpty() ? "" : text2 + text3;
   }

   private void fillRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, int color) {
      if (this.skijaCanvas != null && !(width <= 0.0F) && !(height <= 0.0F) && (color >>> 24 & 0xFF) != 0) {
         SkijaUi.fill(this.skijaCanvas, x, y, width, height, color);
      }
   }

   private void roundedRect(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float cornerRadius, int color) {
      if (this.skijaCanvas != null && !(width <= 0.0F) && !(height <= 0.0F) && (color >>> 24 & 0xFF) != 0) {
         SkijaUi.rounded(
            this.skijaCanvas,
            x,
            y,
            width,
            height,
            Math.max(0.0F, Math.min(cornerRadius, Math.min(width, height) * 0.5F)),
            color
         );
      }
   }

   private void horizontalGradient(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float cornerRadius, int startColor, int endColor) {
      if (this.skijaCanvas != null && !(width <= 0.0F) && !(height <= 0.0F)) {
         float clampedRadius = Math.max(0.0F, Math.min(cornerRadius, Math.min(width, height) * 0.5F));

         try {
            Shader shader = Shader.makeLinearGradient(x, y, x + width, y, new int[]{startColor, endColor});

            try {
               AA_PAINT.setMode(PaintMode.FILL).setShader(shader).setColor(-1).setAlpha(255);
               this.skijaCanvas.drawRRect(RRect.makeXYWH(x, y, width, height, clampedRadius), AA_PAINT);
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

   private void roundedOutline(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float cornerRadius, float thickness, int color) {
      if (this.skijaCanvas != null && !(width <= 0.0F) && !(height <= 0.0F) && !(thickness <= 0.0F)) {
         float halfThickness = thickness * 0.5F;
         float innerWidth = Math.max(0.0F, width - thickness);
         float innerHeight = Math.max(0.0F, height - thickness);
         if (!(innerWidth <= 0.0F) && !(innerHeight <= 0.0F)) {
            float innerRadius = Math.max(0.0F, Math.min(cornerRadius - halfThickness, Math.min(innerWidth, innerHeight) * 0.5F));
            AA_PAINT.setShader(null).setMode(PaintMode.STROKE).setStrokeWidth(thickness).setColor(color).setAlpha(255);
            this.skijaCanvas.drawRRect(RRect.makeXYWH(x + halfThickness, y + halfThickness, innerWidth, innerHeight, innerRadius), AA_PAINT);
            AA_PAINT.setMode(PaintMode.FILL);
         }
      }
   }

   private void drawShadow(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float cornerRadius, float blur, int color) {
      if (this.skijaCanvas != null && !(width <= 0.0F) && !(height <= 0.0F)) {
         float blurRadius = Math.max(0.1F, blur * 0.5F);
         float clampedRadius = Math.max(0.0F, Math.min(cornerRadius, Math.min(width, height) * 0.5F));

         try {
            ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(0.0F, 0.0F, blurRadius, blurRadius, color);

            try {
               AA_PAINT.setMode(PaintMode.FILL).setShader(null).setMaskFilter(null).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
               this.skijaCanvas.drawRRect(RRect.makeXYWH(x, y, width, height, clampedRadius), AA_PAINT);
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

   private static int withAlpha(int color, float alpha) {
      int alphaInt = Mth.clamp(Math.round((color >>> 24 & 0xFF) * Mth.clamp(alpha, 0.0F, 1.0F)), 0, 255);
      return alphaInt << 24 | color & 16777215;
   }

   private static int mixColor(int fromColor, int toColor, float ratio) {
      float clampedRatio = Mth.clamp(ratio, 0.0F, 1.0F);
      int alpha = Math.round((fromColor >>> 24 & 0xFF) + ((toColor >>> 24 & 0xFF) - (fromColor >>> 24 & 0xFF)) * clampedRatio);
      int red = Math.round((fromColor >>> 16 & 0xFF) + ((toColor >>> 16 & 0xFF) - (fromColor >>> 16 & 0xFF)) * clampedRatio);
      int green = Math.round((fromColor >>> 8 & 0xFF) + ((toColor >>> 8 & 0xFF) - (fromColor >>> 8 & 0xFF)) * clampedRatio);
      int blue = Math.round((fromColor & 0xFF) + ((toColor & 0xFF) - (fromColor & 0xFF)) * clampedRatio);
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   private static float easeOutSine(float progress) {
      return (float)Math.sin(
         Mth.clamp(progress, 0.0F, 1.0F)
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

   private void targetPanel(GuiGraphicsExtractor graphics, float x, float y, float width, float height, float cornerRadius, int color) {
      if (MenuThemes.isPrism() && this.skijaCanvas != null) {
         PrismSurfaces.hud(this.skijaCanvas, x, y, width, height, cornerRadius, color);
      } else {
         this.roundedRect(graphics, x, y, width, height, cornerRadius, color);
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
