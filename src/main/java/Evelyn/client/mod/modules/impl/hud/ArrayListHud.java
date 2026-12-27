package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.events.eventbus.EventListener;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.FlowerClient;
import Evelyn.client.api.events.impl.ClientTickEvent;
import Evelyn.client.api.events.impl.InitEvent;
import Evelyn.client.api.utils.math.Animation;
import Evelyn.client.api.utils.math.Easing;
import Evelyn.client.api.utils.render.ColorUtil;
import Evelyn.client.api.utils.render.Render2DUtil;
import Evelyn.client.api.utils.render.TextUtil;
import Evelyn.client.api.utils.skija.SkijaGlowRenderer;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import java.awt.Color;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

public class ArrayListHud extends Module implements HudElement {
   public static ArrayListHud INSTANCE;
   private int elementX = 2;
   private int elementY = 1;
   private HudElement.AlignMode alignMode = HudElement.AlignMode.LEFT;
   private final BooleanSetting sortByLength = this.add(new BooleanSetting("Sort", true));
   private final BooleanSetting renderUp = this.add(new BooleanSetting("RenderUp", false));
   private final BooleanSetting shadow = this.add(new BooleanSetting("Shadow", true));
   private final BooleanSetting lowerCase = this.add(new BooleanSetting("LowerCase", false));
   private final BooleanSetting showSpace = this.add(new BooleanSetting("Space", true));
   private final BooleanSetting forgeHax = this.add(new BooleanSetting("ForgeHax", false));
   private final BooleanSetting listGlow = this.add(new BooleanSetting("Glow", false).setParent());
   private final SliderSetting listGlowRadius = this.add(
      new SliderSetting(
         "GlowRadius",
         3.0,
         0.5,
         8.0,
         0.1,
         () -> this.listGlow.isOpen()
      )
   );
   private final SliderSetting listGlowOpacity = this.add(
      new SliderSetting(
         "GlowOpacity",
         0.6,
         0.1,
         1.0,
         0.05,
         () -> this.listGlow.isOpen()
      )
   );
   private final SliderSetting interval = this.add(
      new SliderSetting(
         "Interval",
         0.0,
         0.0,
         15.0,
         0.1
      )
   );
   private final SliderSetting enableLength = this.add(new SliderSetting("EnableLength", 200, 0, 1000));
   private final SliderSetting disableLength = this.add(new SliderSetting("DisableLength", 200, 0, 1000));
   private final SliderSetting fadeLength = this.add(new SliderSetting("FadeLength", 200, 0, 1000));
   private final EnumSetting<Easing> easing = this.add(new EnumSetting<>("Easing", Easing.CircInOut));
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0)));
   private final EnumSetting<ArrayListHud.ColorMode> colorMode = this.add(new EnumSetting<>("ColorMode", ArrayListHud.ColorMode.Pulse));
   private final SliderSetting pulseSpeed = this.add(
      new SliderSetting(
         "PulseSpeed",
         1.0,
         0.0,
         5.0,
         0.1
      )
   );
   private final SliderSetting pulseCounter = this.add(new SliderSetting("Counter", 10, 1, 50));
   private final ColorSetting endColor = this.add(new ColorSetting("SecondColor", new Color(255, 0, 0)).injectBoolean(true));
   private final SliderSetting rainbowSpeed = this.add(
      new SliderSetting(
         "RainbowSpeed",
         4.0,
         1.0,
         10.0,
         0.1
      )
   );
   private final SliderSetting saturation = this.add(new SliderSetting("Saturation", 130, 1, 255));
   private final SliderSetting rainbowDelay = this.add(new SliderSetting("Delay", 350, 0, 1000));
   private final BooleanSetting backGround = this.add(new BooleanSetting("BackGround", false).setParent());
   private final SliderSetting bgWidth = this.add(
      new SliderSetting(
         "BGWidth", 0.0, 0.0, 15.0, () -> this.backGround.isOpen()
      )
   );
   private final ColorSetting bgColor = this.add(new ColorSetting("BGColor", new Color(0, 0, 0, 100), () -> this.backGround.isOpen()));
   private final ColorSetting rect = this.add(new ColorSetting("Rect", new Color(208, 0, 0)).injectBoolean(false));
   private final ArrayList<ArrayListHud.ModuleInfo> list = new ArrayList<>();
   private boolean modulesTracked = false;
   private final ConcurrentHashMap<String, Identifier> map = new ConcurrentHashMap<>();
   private final ConcurrentHashMap<String, Long> map2 = new ConcurrentHashMap<>();

   public ArrayListHud() {
      this(true);
   }

   public ArrayListHud(boolean useLegacyInitEvent) {
      super("ArrayList", Module.Category.HUD);
      this.setChinese("模块列表");
      INSTANCE = this;
      if (useLegacyInitEvent) {
         FlowerClient.EVENT_BUS.subscribe(new ArrayListHud.InitHandler());
      }
   }

   public void trackModules(Iterable<Module> modules) {
      this.list.clear();
      for (Module module : modules) {
         this.list.add(new ModuleInfo(module));
      }
      this.modulesTracked = true;
   }

   private boolean isRightAligned() {
      return this.alignMode == HudElement.AlignMode.RIGHT;
   }

   private int computeColor(double counter) {
      if (this.colorMode.getValue() == ArrayListHud.ColorMode.Pulse) {
         return this.endColor.booleanValue
            ? ColorUtil.pulseColor(this.color.getValue(), this.endColor.getValue(), counter, this.pulseCounter.getValueInt(), this.pulseSpeed.getValue()).getRGB()
            : ColorUtil.pulseColor(this.color.getValue(), counter, this.pulseCounter.getValueInt(), this.pulseSpeed.getValue()).getRGB();
      } else if (this.colorMode.getValue() == ArrayListHud.ColorMode.Rainbow) {
         double state = Math.ceil(
            (System.currentTimeMillis() * this.rainbowSpeed.getValue() + counter * this.rainbowDelay.getValue()) / 20.0
         );
         return Color.getHSBColor(
               (float)(state % 360.0 / 360.0),
               this.saturation.getValueFloat() / 255.0F,
               1.0F
            )
            .getRGB();
      } else {
         return this.color.getValue().getRGB();
      }
   }

   @EventListener(priority = -999)
   public void onTick(ClientTickEvent event) {
      if (!nullCheck() && this.modulesTracked) {
         if (event.isPost()) {
            for (ArrayListHud.ModuleInfo info : this.list) {
               info.update();
            }

            if (this.sortByLength.getValue()) {
               this.list.sort(Comparator.comparingInt(i -> i.displayText == null ? 0 : -((int)FontManager.getWidth(i.displayText))));
            }

            if (this.listGlow.getValue()) {
               this.cleanupGlowCache();
            }
         }
      }
   }

   @Override
   public void onRender2D(GuiGraphicsExtractor drawContext, float tickDelta) {
      this.renderElement(drawContext, tickDelta);
   }

   @Override
   public String getElementName() {
      return this.getChinese() != null ? this.getChinese() : this.getName();
   }

   @Override
   public int getElementX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX - this.getElementWidth() : this.elementX;
   }

   @Override
   public void setElementX(int x) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = x + this.getElementWidth();
      } else {
         this.elementX = x;
      }
   }

   @Override
   public int getElementY() {
      return this.elementY;
   }

   @Override
   public void setElementY(int y) {
      this.elementY = y;
   }

   @Override
   public int getElementWidth() {
      int maxW = 60;

      for (ArrayListHud.ModuleInfo info : this.list) {
         if (info.displayText != null && (info.isOn || info.animX > 0.0)) {
            int w = (int)FontManager.getWidth(info.displayText);
            if (w > maxW) {
               maxW = w;
            }
         }
      }

      return maxW + 4;
   }

   @Override
   public int getElementHeight() {
      int count = 0;

      for (ArrayListHud.ModuleInfo info : this.list) {
         if (info.isOn || info.animX > 0.0) {
            count++;
         }
      }

      return Math.max(20, (int)((FontManager.getFontHeight() + this.interval.getValue()) * Math.max(count, 1)));
   }

   @Override
   public boolean isElementVisible() {
      return this.isEnabled();
   }

   @Override
   public HudElement.AlignMode getAlignMode() {
      return this.alignMode;
   }

   @Override
   public void setAlignMode(HudElement.AlignMode mode) {
      if (mode != this.alignMode) {
         if (mode == HudElement.AlignMode.RIGHT && this.alignMode == HudElement.AlignMode.LEFT) {
            this.elementX = this.elementX + this.getElementWidth();
         } else if (mode == HudElement.AlignMode.LEFT && this.alignMode == HudElement.AlignMode.RIGHT) {
            this.elementX = this.elementX - this.getElementWidth();
         }

         this.alignMode = mode;
      }
   }

   @Override
   public int getRightAnchorX() {
      return this.alignMode == HudElement.AlignMode.RIGHT ? this.elementX : this.elementX + this.getElementWidth();
   }

   @Override
   public void setRightAnchorX(int rightX) {
      if (this.alignMode == HudElement.AlignMode.RIGHT) {
         this.elementX = rightX;
      } else {
         this.elementX = rightX - this.getElementWidth();
      }
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (this.modulesTracked) {
         float fontHeight = FontManager.getFontHeight();
         boolean fromUp = this.renderUp.getValue();
         float anchorX = this.getElementX();
         int boxWidth = this.getElementWidth();
         boolean rightSide = this.isRightAligned();
         double currentY;
         if (fromUp) {
            currentY = this.elementY + 1.0;
         } else {
            int visCount = 0;

            for (ArrayListHud.ModuleInfo info : this.list) {
               if (info.isOn || info.animX > 0.0) {
                  visCount++;
               }
            }

            currentY = this.elementY + (fontHeight + this.interval.getValue()) * visCount - fontHeight - 1.0;
         }

         double counter = 20.0;

         for (ArrayListHud.ModuleInfo info : this.list) {
            if (!(info.animX <= 0.0) || info.isOn) {
               double textWidth = FontManager.getWidth(info.displayText);
               info.animX = info.animation
                  .get(
                     info.isOn ? textWidth + 1.0 : 0.0,
                     info.isOn ? this.enableLength.getValueInt() : this.disableLength.getValueInt(),
                     this.easing.getValue()
                  );
               double fade = info.fadeAnimation
                  .get(info.isOn ? 1.0 : 0.0, this.fadeLength.getValueInt(), this.easing.getValue());
               if (fade > 0.04) {
                  counter += fromUp ? fade : -fade;
                  int c = ColorUtil.injectAlpha(this.computeColor(counter), (int)(this.color.getValue().getAlpha() * fade));
                  double displayWidth = info.animX;
                  float textX = rightSide ? anchorX + boxWidth - (float)displayWidth : anchorX;
                  if (this.backGround.getValue()) {
                     float bgX = rightSide
                        ? anchorX + boxWidth - (float)displayWidth - this.bgWidth.getValueFloat() / 2.0F
                        : anchorX - this.bgWidth.getValueFloat() / 2.0F;
                     Render2DUtil.drawRect(
                        context.pose(),
                        bgX,
                        (float)currentY - 1.0F - this.interval.getValueFloat() / 2.0F,
                        (float)displayWidth + this.bgWidth.getValueFloat(),
                        fontHeight + this.interval.getValueFloat(),
                        ColorUtil.injectAlpha(this.bgColor.sync ? c : this.bgColor.getValue().getRGB(), (int)(this.bgColor.getValue().getAlpha() * fade))
                     );
                  }

                  boolean textDrawnByGlow = false;
                  if (this.listGlow.getValue() && info.displayText != null && !info.displayText.isEmpty()) {
                     Color itemColor = new Color(c, true);
                     textDrawnByGlow = this.drawGlowText(context, context.pose(), info.displayText, textX, (float)currentY, itemColor, (float)fade);
                  }

                  if (!textDrawnByGlow) {
                     TextUtil.drawString(context, info.displayText, textX, (float)currentY, c, this.shadow.getValue());
                  }

                  if (this.rect.booleanValue) {
                     float rectX = rightSide
                        ? anchorX + boxWidth + this.bgWidth.getValueFloat() / 2.0F
                        : anchorX - this.bgWidth.getValueFloat() / 2.0F - 1.0F;
                     Render2DUtil.drawRect(
                        context.pose(),
                        rectX,
                        (float)currentY - 1.0F - this.interval.getValueFloat() / 2.0F,
                        1.0F,
                        fontHeight + this.interval.getValueFloat(),
                        this.rect.sync ? c : ColorUtil.injectAlpha(this.rect.getValue(), (int)(this.rect.getValue().getAlpha() * fade)).getRGB()
                     );
                  }

                  currentY += fromUp ? (fontHeight + this.interval.getValue()) * fade : -(fontHeight + this.interval.getValue()) * fade;
               }
            }
         }
      }
   }

   private void drawTexture(
      GuiGraphicsExtractor drawContext, Matrix3x2fStack matrices, Identifier texture, float screenX, float screenY, float screenW, float screenH, float alpha
   ) {
      if (SkijaGlowRenderer.isTextureReady(texture)) {
         matrices.pushMatrix();
         matrices.translate(screenX, screenY);
         int w = (int)screenW;
         int h = (int)screenH;
         drawContext.blit(
            RenderPipelines.GUI_TEXTURED,
            texture,
            0,
            0,
            0.0F,
            0.0F,
            w,
            h,
            w,
            h,
            Math.round(Math.max(0.0F, Math.min(1.0F, alpha)) * 255.0F) << 24
               | 16777215
         );
         matrices.popMatrix();
      }
   }

   private boolean drawGlowText(GuiGraphicsExtractor drawContext, Matrix3x2fStack matrices, String text, float x, float y, Color itemColor, float fade) {
      if (text != null && !text.isEmpty() && !(fade < 0.05F)) {
         String strippedText = FontRenderer.stripControlCodes(text);
         if (strippedText.isEmpty()) {
            return false;
         }

         float glowRadius = (float)this.listGlowRadius.getValue();
         float glowOpacity = (float)this.listGlowOpacity.getValue();
         Color textColor = itemColor;
         Color glowColor = new Color(textColor.getRed(), textColor.getGreen(), textColor.getBlue(), Math.min(255, (int)(textColor.getAlpha() * glowOpacity)));
         return this.drawCachedGlowText(drawContext, matrices, strippedText, x, y, textColor, glowColor, glowRadius, fade);
      } else {
         return false;
      }
   }

   private boolean drawCachedGlowText(
      GuiGraphicsExtractor drawContext, Matrix3x2fStack matrices, String text, float x, float y, Color textColor, Color glowColor, float glowRadius, float fade
   ) {
      String cacheKey = String.format(
         "list_%s_%.1f_%08x_%08x_%.2f_%s_%.1f",
         text,
         glowRadius,
         textColor.getRGB(),
         glowColor.getRGB(),
         this.listGlowOpacity.getValue(),
         FontManager.getMode().name(),
         FontManager.getSize()
      );
      Identifier glowTexture = this.map.get(cacheKey);
      Long lastUpdate = this.map2.get(cacheKey);
      boolean needsUpdate = glowTexture == null || lastUpdate == null || System.currentTimeMillis() - lastUpdate > 5000L;
      if (needsUpdate) {
         if (glowTexture != null) {
            SkijaGlowRenderer.cleanupTexture(glowTexture);
         }

         float fontSize = FontManager.isCustom() ? FontManager.getSize() : 9.0F;
         Identifier newTexture = SkijaGlowRenderer.createGlowTexture(text, fontSize, textColor, glowColor, glowRadius, false, null, null);
         if (newTexture == null) {
            return false;
         }

         this.map.put(cacheKey, newTexture);
         this.map2.put(cacheKey, System.currentTimeMillis());
         glowTexture = newTexture;
      }

      if (glowTexture != null && SkijaGlowRenderer.isTextureReady(glowTexture)) {
         float textWidth = FontManager.getWidth(text);
         float textHeight = FontManager.getFontHeight();
         float glowPadding = glowRadius * 3.0F;
         this.drawTexture(
            drawContext,
            matrices,
            glowTexture,
            x - glowPadding,
            y - glowPadding,
            textWidth + glowPadding * 2.0F,
            textHeight + glowPadding * 2.0F,
            fade
         );
         return true;
      } else {
         return false;
      }
   }

   private void cleanupGlowCache() {
      long now = System.currentTimeMillis();
      this.map2.entrySet().removeIf(entry -> {
         if (now - entry.getValue() > 30000L) {
            Identifier id = this.map.remove(entry.getKey());
            if (id != null) {
               SkijaGlowRenderer.cleanupTexture(id);
            }

            return true;
         } else {
            return false;
         }
      });
   }

   @Override
   public String flowerConfigClassId() {
      return "ArrayListHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.sortByLength == setting) {
         return "sortByLength";
      } else if (this.renderUp == setting) {
         return "renderUp";
      } else if (this.shadow == setting) {
         return "shadow";
      } else if (this.lowerCase == setting) {
         return "lowerCase";
      } else if (this.showSpace == setting) {
         return "showSpace";
      } else if (this.forgeHax == setting) {
         return "forgeHax";
      } else if (this.listGlow == setting) {
         return "listGlow";
      } else if (this.listGlowRadius == setting) {
         return "listGlowRadius";
      } else if (this.listGlowOpacity == setting) {
         return "listGlowOpacity";
      } else if (this.interval == setting) {
         return "interval";
      } else if (this.enableLength == setting) {
         return "enableLength";
      } else if (this.disableLength == setting) {
         return "disableLength";
      } else if (this.fadeLength == setting) {
         return "fadeLength";
      } else if (this.easing == setting) {
         return "easing";
      } else if (this.color == setting) {
         return "color";
      } else if (this.colorMode == setting) {
         return "colorMode";
      } else if (this.pulseSpeed == setting) {
         return "pulseSpeed";
      } else if (this.pulseCounter == setting) {
         return "pulseCounter";
      } else if (this.endColor == setting) {
         return "endColor";
      } else if (this.rainbowSpeed == setting) {
         return "rainbowSpeed";
      } else if (this.saturation == setting) {
         return "saturation";
      } else if (this.rainbowDelay == setting) {
         return "rainbowDelay";
      } else if (this.backGround == setting) {
         return "backGround";
      } else if (this.bgWidth == setting) {
         return "bgWidth";
      } else if (this.bgColor == setting) {
         return "bgColor";
      } else {
         return this.rect == setting ? "rect" : super.flowerConfigSettingFieldId(setting);
      }
   }

   private enum ColorMode {
      Custom,
      Pulse,
      Rainbow;
   }

   public class InitHandler {
      @EventListener
      public void onInit(InitEvent event) {
         ArrayListHud.this.trackModules(FlowerClient.MODULE.getModules());
         FlowerClient.EVENT_BUS.unsubscribe(this);
      }
   }

   private class ModuleInfo {
      final Module module;
      String displayText;
      boolean isOn;
      double animX = 0.0;
      final Animation animation = new Animation();
      final Animation fadeAnimation = new Animation();

      ModuleInfo(Module module) {
         this.module = module;
         this.displayText = module.getArrayName();
      }

      void update() {
         this.isOn = this.module.isOn() && this.module.drawn.getValue();
         if (this.isOn) {
            String text = this.module.getArrayName();
            if (ArrayListHud.this.showSpace.getValue()) {
               text = text.replaceAll("([a-z])([A-Z])", "$1 $2");
               if (text.startsWith(" ")) {
                  text = text.replaceFirst(" ", "");
               }
            }

            if (ArrayListHud.this.lowerCase.getValue()) {
               text = text.toLowerCase();
            }

            if (ArrayListHud.this.forgeHax.getValue()) {
               text = text + "§r<";
            }

            this.displayText = text;
         }
      }
   }
}
