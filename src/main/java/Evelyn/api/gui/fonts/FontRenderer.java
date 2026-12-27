package Evelyn.api.gui.fonts;

import Evelyn.client.api.utils.Wrapper;
import Evelyn.client.api.utils.render.GuiDrawing;
import Evelyn.client.api.utils.render.GuiOpacity;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.mod.modules.impl.client.Fonts;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import it.unimi.dsi.fastutil.chars.Char2IntArrayMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectMap;
import it.unimi.dsi.fastutil.objects.Object2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import it.unimi.dsi.fastutil.objects.ObjectIterator;
import it.unimi.dsi.fastutil.objects.ObjectList;
import it.unimi.dsi.fastutil.objects.ObjectListIterator;
import java.awt.Color;
import java.awt.Font;
import java.io.Closeable;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import org.jetbrains.annotations.Contract;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix3x2f;
import org.joml.Matrix3x2fStack;
import org.joml.Matrix3x2fc;
import org.joml.Matrix4f;

public class FontRenderer implements Closeable {
   private static final Char2IntArrayMap colorCodes = new Char2IntArrayMap() {
      {
         this.put('0', 0);
         this.put('1', 170);
         this.put('2', 43520);
         this.put('3', 43690);
         this.put('4', 11141120);
         this.put('5', 11141290);
         this.put('6', 16755200);
         this.put('7', 11184810);
         this.put('8', 5592405);
         this.put('9', 5592575);
         this.put('A', 5635925);
         this.put('B', 5636095);
         this.put('C', 16733525);
         this.put('D', 16733695);
         this.put('E', 16777045);
         this.put('F', 16777215);
      }
   };
   private static final ExecutorService ASYNC_WORKER = Executors.newCachedThreadPool(r -> {
      Thread thread = new Thread(r, "FlowerClient-FontWorker");
      thread.setDaemon(true);
      return thread;
   });
   private final Object2ObjectMap<Identifier, ObjectList<FontRenderer.DrawEntry>> GLYPH_PAGE_CACHE = new Object2ObjectOpenHashMap();
   private final float originalSize;
   private final ObjectList<GlyphMap> maps = new ObjectArrayList();
   private final Int2ObjectMap<Glyph> allGlyphs = new Int2ObjectOpenHashMap();
   private final int charsPerPage;
   private final int padding;
   private final String prebakeGlyphs;
   private int scaleMul = 0;
   private Font font;
   private Font secondFont;
   private int previousGameScale = -1;
   private Future<Void> prebakeGlyphsFuture;
   private boolean initialized;

   protected boolean useGuiOffsets() {
      return true;
   }

   public void drawString(Matrix3x2fc pose, String text, double x, double y, int color) {
      this.drawString(pose, text, x, y, color, false);
   }

   public void drawString(Matrix3x2fc pose, String text, double x, double y, Color color) {
      this.drawString(pose, text, x, y, color.getRGB(), false);
   }

   public void drawString(Matrix3x2fc pose, String text, double x, double y, Color color, boolean shadow) {
      this.drawString(pose, text, x, y, color.getRGB(), shadow);
   }

   public void drawString(Matrix3x2fc pose, String text, double x, double y, int color, boolean shadow) {
      color = GuiOpacity.apply(color);
      if (text != null && !text.isEmpty() && color >>> 24 != 0) {
         GuiGraphicsExtractor context = GuiDrawing.current();
         Matrix3x2fStack stack = context.pose();
         Matrix3x2f snapshot = new Matrix3x2f(pose);
         if (this.useGuiOffsets() && Fonts.INSTANCE != null) {
            x += Fonts.INSTANCE.translate.getValueFloat();
            y += Fonts.INSTANCE.shift.getValueFloat();
         }

         stack.pushMatrix();

         try {
            stack.set(snapshot);
            stack.translate((float)x, (float)y);
            stack.scale(Math.max(0.01F, this.originalSize / 8.0F));
            int lineY = 0;

            for (String line : text.split("\n", -1)) {
               context.text(Minecraft.getInstance().font, line, 0, lineY, color, shadow);
               lineY += 9;
            }
         } finally {
            stack.popMatrix();
         }
      }
   }

   public void drawString(Matrix3x2fc pose, String text, float x, float y, float r, float g, float b, float a) {
      this.drawString(pose, text, x, y, r, g, b, a, false);
   }

   public void drawString(Matrix3x2fc pose, String text, float x, float y, float r, float g, float b, float a, boolean shadow) {
      int color = guiChannel(a) << 24 | guiChannel(r) << 16 | guiChannel(g) << 8 | guiChannel(b);
      this.drawString(pose, text, x, y, color, shadow);
   }

   private static int guiChannel(float channel) {
      return Math.clamp(Math.round(channel * 255.0F), 0, 255);
   }

   public void drawStringWithShadow(Matrix3x2fc pose, String text, double x, double y, int color) {
      this.drawString(pose, text, x, y, color, true);
   }

   public void drawStringWithShadow(Matrix3x2fc pose, String text, double x, double y, Color color) {
      this.drawString(pose, text, x, y, color.getRGB(), true);
   }

   public void drawStringWithShadow(Matrix3x2fc pose, String text, float x, float y, float r, float g, float b, float a) {
      this.drawString(pose, text, x, y, r, g, b, a, true);
   }

   public void drawCenteredString(Matrix3x2fc pose, String text, double x, double y, int color) {
      this.drawString(pose, text, x - this.getWidth(text) / 2.0F, y, color, true);
   }

   public void drawCenteredString(Matrix3x2fc pose, String text, double x, double y, Color color) {
      this.drawCenteredString(pose, text, x, y, color.getRGB());
   }

   public void drawCenteredString(Matrix3x2fc pose, String text, float x, float y, float r, float g, float b, float a) {
      this.drawString(pose, text, x - this.getWidth(text) / 2.0F, y, r, g, b, a, true);
   }

   public void drawGradientString(Matrix3x2fc pose, String text, float x, float y) {
      this.drawString(pose, text, x, y, -1);
   }

   public void drawGradientCenteredString(Matrix3x2fc pose, String text, float x, float y) {
      this.drawString(pose, text, x - this.getWidth(text) / 2.0F, y, -1);
   }

   protected FontRenderer(float sizePx) {
      this.originalSize = sizePx;
      this.charsPerPage = 256;
      this.padding = 0;
      this.prebakeGlyphs = null;
   }

   public FontRenderer(Font font, float sizePx, int charactersPerPage, int paddingBetweenCharacters, @Nullable String prebakeCharacters) {
      this.originalSize = sizePx;
      this.charsPerPage = charactersPerPage;
      this.padding = paddingBetweenCharacters;
      this.prebakeGlyphs = prebakeCharacters;
      this.init(font, sizePx);
   }

   public FontRenderer(Font font, Font secondFont, float sizePx, int charactersPerPage, int paddingBetweenCharacters, @Nullable String prebakeCharacters) {
      this(font, sizePx, charactersPerPage, paddingBetweenCharacters, prebakeCharacters);
      this.secondFont = secondFont.deriveFont(sizePx * this.scaleMul);
   }

   public FontRenderer(Font font, float sizePx) {
      this(font, sizePx, 256, 5, null);
   }

   public FontRenderer(Font font, Font secondFont, float sizePx) {
      this(font, secondFont, sizePx, 256, 5, null);
   }

   private static int floorNearestMulN(int x, int n) {
      return n * (int)Math.floor((double)x / n);
   }

   public static String stripControlCodes(String text) {
      char[] chars = text.toCharArray();
      StringBuilder f = new StringBuilder();

      for (int i = 0; i < chars.length; i++) {
         char c = chars[i];
         if (c == 167) {
            i++;
         } else {
            f.append(c);
         }
      }

      return f.toString();
   }

   @Contract(value = "-> new", pure = true)
   @NotNull
   public static Identifier randomIdentifier() {
      return Identifier.fromNamespaceAndPath("alienclient", "temp/" + randomString());
   }

   private static String randomString() {
      return IntStream.range(0, 32).mapToObj(operand -> String.valueOf((char)new Random().nextInt(97, 123))).collect(Collectors.joining());
   }

   @Contract(value = "_ -> new", pure = true)
   public static int [] RGBIntToRGB(int in) {
      int red = in >> 16 & 0xFF;
      int green = in >> 8 & 0xFF;
      int blue = in & 0xFF;
      return new int[]{red, green, blue};
   }

   public static double roundToDecimal(double n, int point) {
      if (point == 0) {
         return Math.floor(n);
      }

      double factor = Math.pow(10.0, point);
      return Math.round(n * factor) / factor;
   }

   private void sizeCheck() {
      if (Wrapper.mc.getWindow() != null) {
         int gs = Wrapper.mc.getWindow().getGuiScale();
         if (gs != this.previousGameScale) {
            this.close();
            this.init(this.font, this.originalSize);
            if (this.secondFont != null) {
               this.secondFont = this.secondFont.deriveFont(this.originalSize * this.scaleMul);
            }
         }
      }
   }

   private void init(Font font, float sizePx) {
      if (this.initialized) {
         throw new IllegalStateException("Double call to init()");
      }

      this.initialized = true;
      int gs = Wrapper.mc.getWindow() != null ? Wrapper.mc.getWindow().getGuiScale() : 2;
      this.previousGameScale = gs;
      this.scaleMul = gs > 0 ? gs : 2;
      this.font = font.deriveFont(sizePx * this.scaleMul);
      if (this.prebakeGlyphs != null && !this.prebakeGlyphs.isEmpty()) {
         this.prebakeGlyphsFuture = this.prebake();
      }
   }

   private Future<Void> prebake() {
      return ASYNC_WORKER.submit(() -> {
         this.prebakeGlyphs.codePoints().forEach(this::locateGlyph1);
         return null;
      });
   }

   private GlyphMap generateMap(int from, int to) {
      GlyphMap gm;
      if (this.secondFont != null) {
         gm = new GlyphMap(from, to, this.font, this.secondFont, randomIdentifier(), this.padding);
      } else {
         gm = new GlyphMap(from, to, this.font, randomIdentifier(), this.padding);
      }

      this.maps.add(gm);
      return gm;
   }

   private Glyph locateGlyph0(int glyph) {
      ObjectListIterator base = this.maps.iterator();

      while (base.hasNext()) {
         GlyphMap map = (GlyphMap)base.next();
         if (map.contains(glyph)) {
            return map.getGlyph(glyph);
         }
      }

      int basex = floorNearestMulN(glyph, this.charsPerPage);
      GlyphMap glyphMap = this.generateMap(basex, basex + this.charsPerPage);
      return glyphMap.getGlyph(glyph);
   }

   @Nullable
   private Glyph locateGlyph1(int glyph) {
      return (Glyph)this.allGlyphs.computeIfAbsent(glyph, this::locateGlyph0);
   }

   public void drawString(PoseStack stack, String s, double x, double y, int color) {
      float r = (color >> 16 & 0xFF) / 255.0F;
      float g = (color >> 8 & 0xFF) / 255.0F;
      float b = (color & 0xFF) / 255.0F;
      float a = (color >> 24 & 0xFF) / 255.0F;
      this.drawString(stack, s, (float)x, (float)y, r, g, b, a);
   }

   public void drawString(PoseStack stack, String s, double x, double y, Color color) {
      this.drawString(
         stack,
         s,
         (float)x,
         (float)y,
         color.getRed() / 255.0F,
         color.getGreen() / 255.0F,
         color.getBlue() / 255.0F,
         color.getAlpha()
      );
   }

   public void drawString(PoseStack stack, String s, float x, float y, float r, float g, float b, float a) {
      this.drawString(stack, s, x, y, r, g, b, a, false);
   }

   public void drawString(PoseStack stack, String s, double x, double y, int color, boolean shadow) {
      float r = (color >> 16 & 0xFF) / 255.0F;
      float g = (color >> 8 & 0xFF) / 255.0F;
      float b = (color & 0xFF) / 255.0F;
      float a = (color >> 24 & 0xFF) / 255.0F;
      this.drawString(stack, s, (float)x, (float)y, r, g, b, a, shadow);
   }

   public void drawString(PoseStack stack, String s, double x, double y, Color color, boolean shadow) {
      this.drawString(
         stack,
         s,
         (float)x,
         (float)y,
         color.getRed() / 255.0F,
         color.getGreen() / 255.0F,
         color.getBlue() / 255.0F,
         color.getAlpha(),
         shadow
      );
   }

   public void drawStringWithShadow(PoseStack stack, String s, double x, double y, int color) {
      float r = (color >> 16 & 0xFF) / 255.0F;
      float g = (color >> 8 & 0xFF) / 255.0F;
      float b = (color & 0xFF) / 255.0F;
      float a = (color >> 24 & 0xFF) / 255.0F;
      this.drawStringWithShadow(stack, s, (float)x, (float)y, r, g, b, a);
   }

   public void drawStringWithShadow(PoseStack stack, String s, double x, double y, Color color) {
      this.drawStringWithShadow(
         stack,
         s,
         (float)x,
         (float)y,
         color.getRed() / 255.0F,
         color.getGreen() / 255.0F,
         color.getBlue() / 255.0F,
         color.getAlpha()
      );
   }

   public void drawStringWithShadow(PoseStack stack, String s, float x, float y, float r, float g, float b, float a) {
      this.drawString(stack, s, x, y, r, g, b, a, true);
   }

   public void drawString(PoseStack stack, String s, float x, float y, float r, float g, float b, float a, boolean shadow) {
      if (this.prebakeGlyphsFuture != null && !this.prebakeGlyphsFuture.isDone()) {
         try {
            this.prebakeGlyphsFuture.get();
         } catch (ExecutionException | InterruptedException error) {
         }
      }

      this.sizeCheck();
      float r2 = r;
      float g2 = g;
      float b2 = b;
      stack.pushPose();
      y -= 3.0F;
      stack.translate(roundToDecimal(x, 1), roundToDecimal(y, 1), 0.0);
      stack.scale(1.0F / this.scaleMul, 1.0F / this.scaleMul, 1.0F);
      Matrix4f mat = stack.last().pose();
      int[] codePoints = s.codePoints().toArray();
      float xOffset = 0.0F;
      float yOffset = 0.0F;
      boolean inSel = false;
      int lineStart = 0;
      synchronized (this.GLYPH_PAGE_CACHE) {
         for (int i = 0; i < codePoints.length; i++) {
            int c = codePoints[i];
            if (inSel) {
               inSel = false;
               int c1 = Character.toUpperCase(c);
               if (colorCodes.containsKey((char)c1)) {
                  int ii = colorCodes.get((char)c1);
                  int[] col = RGBIntToRGB(ii);
                  r2 = col[0] / 255.0F;
                  g2 = col[1] / 255.0F;
                  b2 = col[2] / 255.0F;
               } else if (c1 == 82) {
                  r2 = r;
                  g2 = g;
                  b2 = b;
               }
            } else if (c == 167) {
               inSel = true;
            } else if (c == 10) {
               String subStr = new String(codePoints, lineStart, i - lineStart);
               yOffset += this.getStringHeight(subStr) * this.scaleMul;
               xOffset = 0.0F;
               lineStart = i + 1;
            } else {
               Glyph glyph = this.locateGlyph1(c);
               if (glyph != null) {
                  if (glyph.value() != 32) {
                     Identifier i1 = glyph.owner().bindToTexture;
                     if (shadow) {
                        FontRenderer.DrawEntry shadowEntry = new FontRenderer.DrawEntry(
                           xOffset + 1.0F,
                           yOffset + 1.0F,
                           0.0F,
                           0.0F,
                           0.0F,
                           glyph
                        );
                        ((ObjectList)this.GLYPH_PAGE_CACHE.computeIfAbsent(i1, integer -> new ObjectArrayList())).add(shadowEntry);
                     }

                     FontRenderer.DrawEntry entry = new FontRenderer.DrawEntry(xOffset, yOffset, r2, g2, b2, glyph);
                     ((ObjectList)this.GLYPH_PAGE_CACHE.computeIfAbsent(i1, integer -> new ObjectArrayList())).add(entry);
                  }

                  xOffset += glyph.width();
               }
            }
         }

         ObjectIterator objectIterator = this.GLYPH_PAGE_CACHE.keySet().iterator();

         while (objectIterator.hasNext()) {
            Identifier identifier = (Identifier)objectIterator.next();
            List<FontRenderer.DrawEntry> objects = (List<FontRenderer.DrawEntry>)this.GLYPH_PAGE_CACHE.get(identifier);
            BufferBuilder bb = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);

            for (FontRenderer.DrawEntry object : objects) {
               float xo = object.atX;
               float yo = object.atY;
               float cr = object.r;
               float cg = object.g;
               float cb = object.b;
               Glyph glyph = object.toDraw;
               GlyphMap owner = glyph.owner();
               float w = glyph.width();
               float h = glyph.height();
               float u1 = (float)glyph.u() / owner.width;
               float v1 = (float)glyph.v() / owner.height;
               float u2 = (float)(glyph.u() + glyph.width()) / owner.width;
               float v2 = (float)(glyph.v() + glyph.height()) / owner.height;
               bb.addVertex(mat, xo + 0.0F, yo + h, 0.0F).setUv(u1, v2).setColor(cr, cg, cb, a);
               bb.addVertex(mat, xo + w, yo + h, 0.0F).setUv(u2, v2).setColor(cr, cg, cb, a);
               bb.addVertex(mat, xo + w, yo + 0.0F, 0.0F).setUv(u2, v1).setColor(cr, cg, cb, a);
               bb.addVertex(mat, xo + 0.0F, yo + 0.0F, 0.0F).setUv(u1, v1).setColor(cr, cg, cb, a);
            }

            WorldDrawing.drawTexture(bb.buildOrThrow(), identifier, false);
         }

         this.GLYPH_PAGE_CACHE.clear();
      }

      stack.popPose();
   }

   public void drawCenteredString(PoseStack stack, String s, double x, double y, int color) {
      float r = (color >> 16 & 0xFF) / 255.0F;
      float g = (color >> 8 & 0xFF) / 255.0F;
      float b = (color & 0xFF) / 255.0F;
      float a = (color >> 24 & 0xFF) / 255.0F;
      this.drawStringWithShadow(stack, s, (float)(x - this.getWidth(s) / 2.0F), (float)y, r, g, b, a);
   }

   public void drawCenteredString(PoseStack stack, String s, double x, double y, Color color) {
      this.drawStringWithShadow(
         stack,
         s,
         (float)(x - this.getWidth(s) / 2.0F),
         (float)y,
         color.getRed() / 255.0F,
         color.getGreen() / 255.0F,
         color.getBlue() / 255.0F,
         color.getAlpha() / 255.0F
      );
   }

   public void drawCenteredString(PoseStack stack, String s, float x, float y, float r, float g, float b, float a) {
      this.drawStringWithShadow(stack, s, x - this.getWidth(s) / 2.0F, y, r, g, b, a);
   }

   public float getWidth(String text) {
      int[] c = stripControlCodes(text).codePoints().toArray();
      float currentLine = 0.0F;
      float maxPreviousLines = 0.0F;

      for (int c1 : c) {
         if (c1 == 10) {
            maxPreviousLines = Math.max(currentLine, maxPreviousLines);
            currentLine = 0.0F;
         } else {
            Glyph glyph = this.locateGlyph1(c1);
            currentLine += glyph == null ? 0.0F : (float)glyph.width() / this.scaleMul;
         }
      }

      return Math.max(currentLine, maxPreviousLines);
   }

   public float getStringHeight(String text) {
      int[] c = stripControlCodes(text).codePoints().toArray();
      if (c.length == 0) {
         c = new int[]{32};
      }

      float currentLine = 0.0F;
      float previous = 0.0F;

      for (int c1 : c) {
         if (c1 == 10) {
            if (currentLine == 0.0F) {
               currentLine = this.locateGlyph1(32) == null
                  ? 0.0F
                  : (float)Objects.requireNonNull(this.locateGlyph1(32)).height() / this.scaleMul;
            }

            previous += currentLine;
            currentLine = 0.0F;
         } else {
            Glyph glyph = this.locateGlyph1(c1);
            currentLine = Math.max(glyph == null ? 0.0F : (float)glyph.height() / this.scaleMul, currentLine);
         }
      }

      return currentLine + previous;
   }

   @Override
   public void close() {
      try {
         if (this.prebakeGlyphsFuture != null && !this.prebakeGlyphsFuture.isDone() && !this.prebakeGlyphsFuture.isCancelled()) {
            this.prebakeGlyphsFuture.cancel(true);
            this.prebakeGlyphsFuture.get();
            this.prebakeGlyphsFuture = null;
         }

         ObjectListIterator objectListIterator = this.maps.iterator();

         while (objectListIterator.hasNext()) {
            GlyphMap map = (GlyphMap)objectListIterator.next();
            map.destroy();
         }

         this.maps.clear();
         this.allGlyphs.clear();
         this.initialized = false;
      } catch (Exception error) {
      }
   }

   public float getFontHeight(String str) {
      return this.getStringHeight(str);
   }

   public float getFontHeight() {
      return this.getStringHeight("A");
   }

   public void drawGradientString(PoseStack stack, String s, float x, float y) {
      this.drawString(
         stack, s, x, y, 255.0F, 255.0F, 255.0F, 255.0F
      );
   }

   public void drawGradientCenteredString(PoseStack matrices, String s, float x, float y) {
      this.drawGradientString(matrices, s, x - this.getWidth(s) / 2.0F, y);
   }

   record DrawEntry(float atX, float atY, float r, float g, float b, Glyph toDraw) {
   }
}
