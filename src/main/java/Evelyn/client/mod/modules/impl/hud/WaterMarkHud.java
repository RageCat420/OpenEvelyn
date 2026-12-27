package Evelyn.client.mod.modules.impl.hud;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.client.api.utils.render.GuiTextures;
import Evelyn.client.api.utils.skija.SkijaGlowRenderer;
import Evelyn.client.mod.modules.HudElement;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.impl.client.Fonts;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import Evelyn.client.mod.modules.settings.impl.StringSetting;
import java.awt.Color;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.joml.Matrix3x2fStack;

public class WaterMarkHud extends Module implements HudElement {
   public static WaterMarkHud INSTANCE;
   private static final Identifier a = Identifier.fromNamespaceAndPath("flower", "textures/images/wurst_128.png");
   private static final float b = 72.0F;
   private static final float c = 18.0F;
   private static final String d = "v7.44 MC1.20";
   private int e = 2;
   private int f = 2;
   public final EnumSetting<WaterMarkHud.Mode> mode = this.add(new EnumSetting<>("Mode", WaterMarkHud.Mode.Custom));
   public final EnumSetting<WaterMarkHud.FlowerClientFontMode> flowerFont = this.add(
      new EnumSetting<>("FlowerClientFont", WaterMarkHud.FlowerClientFontMode.Default, () -> this.mode.is(WaterMarkHud.Mode.FlowerClient))
   );
   public final SliderSetting glitchInterval = this.add(
      new SliderSetting(
         "GlitchInterval",
         1050.0,
         200.0,
         3000.0,
         50.0,
         () -> this.mode.is(WaterMarkHud.Mode.FlowerClient)
      )
   );
   public final SliderSetting glitchDuration = this.add(
      new SliderSetting(
         "GlitchDuration",
         230.0,
         50.0,
         1000.0,
         10.0,
         () -> this.mode.is(WaterMarkHud.Mode.FlowerClient)
      )
   );
   public final SliderSetting jitterInterval = this.add(
      new SliderSetting(
         "JitterInterval",
         25.0,
         10.0,
         200.0,
         5.0,
         () -> this.mode.is(WaterMarkHud.Mode.FlowerClient)
      )
   );
   private final StringSetting title = this.add(
      new StringSetting("Title", "%hackname% %version%", () -> this.mode.is(WaterMarkHud.Mode.Custom) || this.mode.is(WaterMarkHud.Mode.FlowerClient))
   );
   private final SliderSetting size = this.add(
      new SliderSetting(
         "Size",
         8.0,
         1.0,
         20.0,
         0.1,
         () -> this.mode.is(WaterMarkHud.Mode.Custom) || this.mode.is(WaterMarkHud.Mode.FlowerClient)
      )
   );
   private final BooleanSetting shadow = this.add(
      new BooleanSetting("Shadow", true, () -> this.mode.is(WaterMarkHud.Mode.Custom) || this.mode.is(WaterMarkHud.Mode.FlowerClient))
   );
   private final ColorSetting color = this.add(new ColorSetting("Color", new Color(208, 0, 0), () -> this.mode.is(WaterMarkHud.Mode.Custom)));
   public final BooleanSetting artist = this.add(new BooleanSetting("Artist", false, () -> this.mode.is(WaterMarkHud.Mode.Custom)));
   private final BooleanSetting glow = this.add(new BooleanSetting("Glow", true, () -> this.mode.is(WaterMarkHud.Mode.Custom)).setParent());
   private final SliderSetting glowRadius = this.add(
      new SliderSetting(
         "GlowRadius",
         4.5,
         0.1,
         10.0,
         0.1,
         () -> this.mode.is(WaterMarkHud.Mode.Custom) && this.glow.isOpen()
      )
   );
   private final SliderSetting glowOpacity = this.add(
      new SliderSetting(
         "GlowOpacity",
         1.0,
         0.1,
         1.0,
         0.05,
         () -> this.mode.is(WaterMarkHud.Mode.Custom) && this.glow.isOpen()
      )
   );
   private final SliderSetting glowYOffset = this.add(
      new SliderSetting(
         "GlowYOffset",
         0.0,
         -20.0,
         10.0,
         0.1,
         () -> this.mode.is(WaterMarkHud.Mode.Custom) && this.glow.isOpen()
      )
   );
   private final BooleanSetting glowGradient = this.add(new BooleanSetting("Gradient", false, () -> this.mode.is(WaterMarkHud.Mode.Custom) && this.glow.isOpen()));
   private final SliderSetting wurstLogoScale = this.add(
      new SliderSetting(
         "LogoScale",
         1.0,
         0.5,
         2.0,
         0.05,
         () -> this.mode.is(WaterMarkHud.Mode.Wurst)
      )
   );
   private Identifier id = null;
   private String text2 = "";
   private long p = 0L;
   private long q = 0L;
   private long r = 0L;
   private boolean s = false;
   private float t = 0.0F;
   private float u = 0.0F;
   private final float[] array = new float[3];
   private final float[] array2 = new float[3];
   private final float[] array3 = new float[3];

   public WaterMarkHud() {
      super("WaterMark", Module.Category.HUD);
      this.setChinese("水印");
      INSTANCE = this;
   }

   public void setWatermarkText(String text) {
      this.title.setValue(text);
   }

   public String getWatermarkTextValue() {
      return this.title.getValue();
   }

   private String a() {
      return this.title.getValue().replaceAll("%version%", "4.0").replaceAll("%hackname%", "Alien");
   }

   private Color b() {
      return this.color.getValue();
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
      return this.e;
   }

   @Override
   public void setElementX(int x) {
      this.e = x;
   }

   @Override
   public int getElementY() {
      return this.f;
   }

   @Override
   public void setElementY(int y) {
      this.f = y;
   }

   @Override
   public int getElementWidth() {
      if (this.mode.is(WaterMarkHud.Mode.Wurst)) {
         return (int)this.e();
      }

      if (this.mode.is(WaterMarkHud.Mode.FlowerClient)) {
         return (int)this.d().getWidth(this.a()) + 4;
      }

      if (this.artist.getValue()) {
         FontRenderer artistFont = this.g();
         if (artistFont != null) {
            return (int)artistFont.getWidth(this.a()) + 4;
         }
      }

      return this.j() ? (int)(mc.font.width(this.a()) * this.k()) + 4 : (int)this.h().getWidth(this.a()) + 4;
   }

   @Override
   public int getElementHeight() {
      if (this.mode.is(WaterMarkHud.Mode.Wurst)) {
         return (int)this.f();
      }

      if (this.mode.is(WaterMarkHud.Mode.FlowerClient)) {
         return (int)this.d().getFontHeight() + 4;
      }

      if (this.artist.getValue()) {
         FontRenderer artistFont = this.g();
         if (artistFont != null) {
            return (int)artistFont.getFontHeight() + 4;
         }
      }

      return this.j() ? (int)(9.0F * this.k()) + 4 : (int)this.h().getFontHeight() + 4;
   }

   @Override
   public boolean isElementVisible() {
      return this.isEnabled();
   }

   @Override
   public void renderElement(GuiGraphicsExtractor context, float tickDelta) {
      if (this.isEnabled()) {
         if (this.mode.is(WaterMarkHud.Mode.Wurst)) {
            this.l();
            this.a(context);
         } else {
            String text = this.a();
            if (text == null || text.isEmpty()) {
               this.l();
            } else if (this.mode.is(WaterMarkHud.Mode.FlowerClient)) {
               this.l();
               this.a(context, text);
            } else {
               this.b(context, text);
            }
         }
      }
   }

   private void a(GuiGraphicsExtractor context, String text) {
      Matrix3x2fStack ms = context.pose();
      FontRenderer fr = this.d();
      float textWidth = fr.getWidth(text);
      float textHeight = fr.getFontHeight();
      long time = System.currentTimeMillis();
      long interval = (long)this.glitchInterval.getValue();
      long duration = (long)this.glitchDuration.getValue();
      long jitterRate = (long)this.jitterInterval.getValue();
      long timeSinceLast = time - this.q;
      if (timeSinceLast > interval) {
         this.q = time;
         this.r = time;
         this.s = true;
         this.a(textHeight);
      } else if (this.s && timeSinceLast > duration) {
         this.s = false;
         this.c();
      } else if (this.s && time - this.r > jitterRate) {
         this.r = time;
         this.b(textHeight);
      }

      this.a(ms, fr, text, this.e, this.f, this.t, this.u);
      if (this.s) {
         for (int i = 0; i < 3; i++) {
            if (this.array3[i] != 0.0F) {
               int sx = this.e - 15;
               int sy = (int)(this.f + this.array[i]);
               int sw = (int)textWidth + 30;
               int sh = (int)this.array2[i];
               context.enableScissor(sx, sy, sx + sw, sy + sh);
               this.a(ms, fr, text, this.e + this.array3[i], this.f, this.t * 1.8F, this.u * 1.8F);
               context.disableScissor();
            }
         }
      }
   }

   private void a(float textHeight) {
      this.t = (float)((Math.random() - 0.5) * 6.0);
      this.u = (float)((Math.random() - 0.5) * 6.0);

      for (int i = 0; i < 3; i++) {
         this.array[i] = (float)(Math.random() * textHeight);
         this.array2[i] = (float)(Math.random() * (textHeight / 2.5));
         this.array3[i] = (float)((Math.random() - 0.5) * 12.0);
      }
   }

   private void b(float textHeight) {
      this.t = (float)((Math.random() - 0.5) * 6.0);
      this.u = (float)((Math.random() - 0.5) * 6.0);
      if (Math.random() > 0.5) {
         for (int i = 0; i < 3; i++) {
            this.array3[i] = (float)((Math.random() - 0.5) * 12.0);
         }
      }
   }

   private void c() {
      this.t = 0.0F;
      this.u = 0.0F;

      for (int i = 0; i < 3; i++) {
         this.array3[i] = 0.0F;
      }
   }

   private void a(Matrix3x2fStack ms, FontRenderer fr, String text, float x, float y, float offL, float offR) {
      if (offL != 0.0F || offR != 0.0F) {
         fr.drawString(
            ms,
            text,
            x + offL,
            y,
            0.0F,
            1.0F,
            1.0F,
            0.75F,
            false
         );
         fr.drawString(
            ms,
            text,
            x + offR,
            y,
            1.0F,
            0.0F,
            0.15F,
            0.75F,
            false
         );
      }

      fr.drawString(
         ms,
         text,
         x,
         y,
         1.0F,
         1.0F,
         1.0F,
         1.0F,
         this.shadow.getValue()
      );
   }

   private FontRenderer d() {
      float s = this.size.getValueFloat();
      FontRenderer fr = null;
      if (this.flowerFont.is(WaterMarkHud.FlowerClientFontMode.OXANIUM)) {
         fr = FontManager.getOxaniumFont(s);
      } else if (this.flowerFont.is(WaterMarkHud.FlowerClientFontMode.ORBITRON)) {
         fr = FontManager.getOrbitronFont(s);
      }

      return fr != null ? fr : this.h();
   }

   private void b(GuiGraphicsExtractor context, String text) {
      Matrix3x2fStack ms = context.pose();
      Color textColor = this.b();
      if (!this.glow.getValue()) {
         this.l();
         this.a(context, ms, text, textColor);
      } else if (!this.artist.getValue() && this.j()) {
         this.l();
         this.b(context, ms, text, textColor);
      } else {
         Color glowColor = new Color(
            textColor.getRed(), textColor.getGreen(), textColor.getBlue(), Math.min(255, (int)(textColor.getAlpha() * this.glowOpacity.getValue()))
         );
         boolean artistFont = this.artist.getValue();
         String forceFont = artistFont ? "borel-regular.ttf" : null;
         float fontSize = this.size.getValueFloat();
         String config = String.format(
            "%s_%.1f_%.2f_%.1f_%08x_%08x_%b_%b_%s_%.1f_%s",
            text,
            this.glowRadius.getValue(),
            this.glowOpacity.getValue(),
            this.glowYOffset.getValue(),
            textColor.getRGB(),
            glowColor.getRGB(),
            this.glowGradient.getValue(),
            artistFont,
            FontManager.getMode().name(),
            fontSize,
            forceFont
         );
         boolean needsUpdate = this.id == null || !config.equals(this.text2) || System.currentTimeMillis() - this.p > 5000L;
         if (needsUpdate) {
            this.l();
            this.id = SkijaGlowRenderer.createGlowTexture(
               text, fontSize, textColor, glowColor, this.glowRadius.getValueFloat(), this.glowGradient.getValue(), this.glowGradient.getValue() ? glowColor : null, forceFont
            );
            this.text2 = config;
            this.p = System.currentTimeMillis();
         }

         if (this.id != null && SkijaGlowRenderer.isTextureReady(this.id)) {
            this.a(context, ms, text);
         } else {
            this.a(context, ms, text, textColor);
         }
      }
   }

   private void a(GuiGraphicsExtractor context, Matrix3x2fStack matrixStack, String text, Color textColor) {
      if (this.artist.getValue()) {
         FontRenderer artistFont = this.g();
         if (artistFont != null) {
            artistFont.drawString(
               matrixStack,
               text,
               this.e,
               this.f,
               textColor.getRed() / 255.0F,
               textColor.getGreen() / 255.0F,
               textColor.getBlue() / 255.0F,
               textColor.getAlpha() / 255.0F,
               this.shadow.getValue()
            );
            return;
         }
      }

      if (this.j()) {
         this.c(context, matrixStack, text, textColor);
      } else {
         this.h()
            .drawString(
               matrixStack,
               text,
               this.e,
               this.f,
               textColor.getRed() / 255.0F,
               textColor.getGreen() / 255.0F,
               textColor.getBlue() / 255.0F,
               textColor.getAlpha() / 255.0F,
               this.shadow.getValue()
            );
      }
   }

   private void a(GuiGraphicsExtractor context, Matrix3x2fStack matrixStack, String text) {
      float textWidth = this.a(text);
      float textHeight = this.i();
      float glowPadding = this.glowRadius.getValueFloat() * 3.0F;
      matrixStack.pushMatrix();
      matrixStack.translate(this.e - glowPadding, this.f + this.glowYOffset.getValueFloat() - glowPadding);
      GuiTextures.draw(
         context,
         this.id,
         0,
         0,
         (int)(textWidth + glowPadding * 2.0F),
         (int)(textHeight + glowPadding * 2.0F),
         -1
      );
      matrixStack.popMatrix();
   }

   private void a(GuiGraphicsExtractor context) {
      Matrix3x2fStack matrixStack = context.pose();
      float scale = this.wurstLogoScale.getValueFloat();
      float scaledWidth = 72.0F * scale;
      float scaledHeight = 18.0F * scale;
      float textScale = 0.95F;
      float textWidth = mc.font.width("v7.44 MC1.20") * textScale;
      float backgroundWidth = textWidth + scaledWidth + 3.0F;
      float backgroundHeight = 11.0F * scale;
      float logoY = this.f + 3.0F * scale;
      float backgroundY = logoY + 7.0F - 2.0F * scale;
      context.fill(this.e, (int)backgroundY, (int)(this.e + backgroundWidth), (int)(backgroundY + backgroundHeight), new Color(255, 255, 255, 80).getRGB());
      matrixStack.pushMatrix();
      matrixStack.translate(this.e, logoY);
      matrixStack.scale(scale, scale);
      GuiTextures.draw(context, a, 0, 0, 72, 18, -1);
      matrixStack.popMatrix();
      matrixStack.pushMatrix();
      matrixStack.translate(this.e + scaledWidth + scale, logoY + 7.0F);
      matrixStack.scale(textScale, textScale);
      context.text(mc.font, "v7.44 MC1.20", 0, 0, Color.WHITE.getRGB(), false);
      matrixStack.popMatrix();
   }

   private float e() {
      float scale = this.wurstLogoScale.getValueFloat();
      float textScale = 0.95F;
      return mc.font.width("v7.44 MC1.20") * textScale + 72.0F * scale + 3.0F;
   }

   private float f() {
      return 21.0F * this.wurstLogoScale.getValueFloat();
   }

   private void b(GuiGraphicsExtractor context, Matrix3x2fStack matrixStack, String text, Color textColor) {
      float radius = this.glowRadius.getValueFloat();
      float yOffset = this.glowYOffset.getValueFloat();
      int layers = Math.max(1, (int)Math.ceil(radius * 2.0F));

      for (int i = layers; i > 0; i--) {
         float offset = i * 0.35F;
         int alpha = Math.min(255, (int)(textColor.getAlpha() * this.glowOpacity.getValue() / (i + 1)));
         Color glowColor = new Color(textColor.getRed(), textColor.getGreen(), textColor.getBlue(), alpha);
         this.a(context, matrixStack, text, glowColor, -offset, yOffset - offset);
         this.a(context, matrixStack, text, glowColor, offset, yOffset - offset);
         this.a(context, matrixStack, text, glowColor, -offset, yOffset + offset);
         this.a(context, matrixStack, text, glowColor, offset, yOffset + offset);
      }

      this.a(context, matrixStack, text, textColor, 0.0F, yOffset);
   }

   private void c(GuiGraphicsExtractor context, Matrix3x2fStack matrixStack, String text, Color textColor) {
      this.a(context, matrixStack, text, textColor, 0.0F, 0.0F);
   }

   private void a(GuiGraphicsExtractor context, Matrix3x2fStack matrixStack, String text, Color textColor, float offsetX, float offsetY) {
      float scale = this.k();
      matrixStack.pushMatrix();
      matrixStack.translate(this.e + offsetX, this.f + offsetY);
      matrixStack.scale(scale, scale);
      context.text(mc.font, text, 0, 0, textColor.getRGB(), this.shadow.getValue());
      matrixStack.popMatrix();
   }

   private FontRenderer g() {
      return FontManager.getArtistFont(this.size.getValueFloat());
   }

   private FontRenderer h() {
      return FontManager.get(this.size.getValueFloat());
   }

   private float a(String text) {
      if (this.artist.getValue()) {
         FontRenderer artistFont = this.g();
         if (artistFont != null) {
            return artistFont.getWidth(text);
         }
      }

      return this.j() ? mc.font.width(text) * this.k() : this.h().getWidth(text);
   }

   private float i() {
      if (this.artist.getValue()) {
         FontRenderer artistFont = this.g();
         if (artistFont != null) {
            return artistFont.getFontHeight();
         }
      }

      return this.j() ? 9.0F * this.k() : this.h().getFontHeight();
   }

   private boolean j() {
      return FontManager.getMode() == Fonts.FontMode.MINECRAFT;
   }

   private float k() {
      return this.size.getValueFloat() / 8.0F;
   }

   private void l() {
      if (this.id != null) {
         SkijaGlowRenderer.cleanupTexture(this.id);
         this.id = null;
      }

      this.text2 = "";
      this.p = 0L;
   }

   @Override
   public void onDisable() {
      super.onDisable();
      this.l();
   }

   @Override
   public String flowerConfigClassId() {
      return "WaterMarkHud";
   }

   @Override
   public String flowerConfigSettingFieldId(Setting setting) {
      if (this.mode == setting) {
         return "mode";
      } else if (this.flowerFont == setting) {
         return "flowerFont";
      } else if (this.glitchInterval == setting) {
         return "glitchInterval";
      } else if (this.glitchDuration == setting) {
         return "glitchDuration";
      } else if (this.jitterInterval == setting) {
         return "jitterInterval";
      } else if (this.title == setting) {
         return "title";
      } else if (this.size == setting) {
         return "size";
      } else if (this.shadow == setting) {
         return "shadow";
      } else if (this.color == setting) {
         return "color";
      } else if (this.artist == setting) {
         return "artist";
      } else if (this.glow == setting) {
         return "glow";
      } else if (this.glowRadius == setting) {
         return "glowRadius";
      } else if (this.glowOpacity == setting) {
         return "glowOpacity";
      } else if (this.glowYOffset == setting) {
         return "glowYOffset";
      } else if (this.glowGradient == setting) {
         return "glowGradient";
      } else {
         return this.wurstLogoScale == setting ? "wurstLogoScale" : super.flowerConfigSettingFieldId(setting);
      }
   }

   public enum FlowerClientFontMode {
      Default,
      OXANIUM,
      ORBITRON;
   }

   public enum Mode {
      Custom,
      Wurst,
      FlowerClient;
   }
}
