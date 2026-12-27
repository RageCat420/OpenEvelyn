package Evelyn.visual.render;

import Evelyn.visual.Setsuna;
import io.github.humbleui.skija.BlendMode;
import io.github.humbleui.skija.Canvas;
import io.github.humbleui.skija.Data;
import io.github.humbleui.skija.FilterTileMode;
import io.github.humbleui.skija.Font;
import io.github.humbleui.skija.FontEdging;
import io.github.humbleui.skija.FontHinting;
import io.github.humbleui.skija.FontMetrics;
import io.github.humbleui.skija.FontMgr;
import io.github.humbleui.skija.FontStyle;
import io.github.humbleui.skija.ImageFilter;
import io.github.humbleui.skija.Paint;
import io.github.humbleui.skija.PaintMode;
import io.github.humbleui.skija.Shader;
import io.github.humbleui.skija.Typeface;
import io.github.humbleui.skija.impl.Managed;
import io.github.humbleui.types.RRect;
import io.github.humbleui.types.Rect;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Stream;

public final class SkijaUi {
   public static final String CLIENT_FONT = "Client";
   private static final float FONT_SIZE = 9.0F;
   private static final long MAX_IMPORTED_FONT_BYTES = 67108864L;
   private static final String[] FONT_FAMILIES = new String[]{"Microsoft YaHei UI", "Microsoft YaHei", "Segoe UI"};
   private static final Paint SHAPE_PAINT = new Paint().setAntiAlias(false);
   private static final Paint GRADIENT_PAINT = new Paint().setAntiAlias(true).setDither(true);
   private static final Paint TEXT_PAINT = new Paint().setAntiAlias(true);
   private static final Typeface REGULAR_TYPEFACE = loadTypeface("/assets/setsuna/tritium/fonts/pf_normal.ttf", FontStyle.NORMAL);
   private static final Typeface BOLD_TYPEFACE = loadTypeface("/assets/setsuna/tritium/fonts/pf_middleblack.ttf", FontStyle.BOLD);
   private static final Typeface TEXT_FALLBACK_TYPEFACE = findTypeface(FontStyle.NORMAL);
   private static final Typeface TRITIUM_CONTROLS_TYPEFACE = loadTypeface("/assets/setsuna/tritium/fonts/icomoon.ttf", FontStyle.NORMAL);
   private static final Typeface TRITIUM_MUSIC_TYPEFACE = loadTypeface("/assets/setsuna/tritium/fonts/music.ttf", FontStyle.NORMAL);
   private static final Typeface CLIENT_ICONS_TYPEFACE = loadTypeface("/assets/setsuna/textures/Font/icon.ttf", FontStyle.NORMAL);
   private static final Typeface LUCIDE_ICONS_TYPEFACE = loadTypeface("/assets/setsuna/fonts/lucide/lucide.ttf", FontStyle.NORMAL);
   private static final Map<SkijaUi.FontKey, Font> TEXT_FONTS = new HashMap<>();
   private static final Map<Integer, Font> TEXT_FALLBACK_FONTS = new HashMap<>();
   private static final Map<String, Typeface> IMPORTED_TYPEFACES = new LinkedHashMap<>();
   private static final Map<String, Path> IMPORTED_FILES = new LinkedHashMap<>();
   private static final List<Font> RETIRED_TEXT_FONTS = new ArrayList<>();
   private static final List<Typeface> RETIRED_IMPORTED_TYPEFACES = new ArrayList<>();
   private static final Map<Integer, Font> TRITIUM_CONTROLS_FONTS = new HashMap<>();
   private static final Map<Integer, Font> TRITIUM_MUSIC_FONTS = new HashMap<>();
   private static final Map<Integer, Font> CLIENT_ICON_FONTS = new HashMap<>();
   private static final Map<Integer, Font> LUCIDE_ICON_FONTS = new HashMap<>();
   private static final ThreadLocal<String> FONT_OVERRIDE = new ThreadLocal<>();
   private static String activeFont = "Client";
   private static boolean importedFontsLoaded;

   private SkijaUi() {
   }

   public static void fill(Canvas canvas, float var1, float var2, float var3, float var4, int var5) {
      SHAPE_PAINT.setAntiAlias(false).setColor(var5);
      canvas.drawRect(Rect.makeXYWH(var1, var2, var3, var4), SHAPE_PAINT);
   }

   public static void rounded(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6) {
      SHAPE_PAINT.setAntiAlias(true).setColor(var6);
      canvas.drawRRect(RRect.makeXYWH(var1, var2, var3, var4, var5), SHAPE_PAINT);
   }

   public static void gradient(Canvas canvas, float var1, float var2, float var3, float var4, int var5, int var6, boolean var7, float var8) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         float var9 = var7 ? var1 : var1 + var3;
         float var10 = var7 ? var2 + var4 : var2;

         try {
            Shader shader = Shader.makeLinearGradient(var1, var2, var9, var10, new int[]{var5, var6});

            try {
               GRADIENT_PAINT.setShader(shader).setColor(-1).setAlpha(255);
               if (var8 > 0.0F) {
                  canvas.drawRRect(RRect.makeXYWH(var1, var2, var3, var4, var8), GRADIENT_PAINT);
               } else {
                  canvas.drawRect(Rect.makeXYWH(var1, var2, var3, var4), GRADIENT_PAINT);
               }
            } catch (Throwable error) {
               if (shader != null) {
                  try {
                     shader.close();
                  } catch (Throwable error2) {
                     error.addSuppressed(error2);
                  }
               }

               throw error;
            }

            if (shader != null) {
               shader.close();
            }
         } finally {
            GRADIENT_PAINT.setShader(null).setAlpha(255);
         }
      }
   }

   public static void gradientDiagonal(Canvas canvas, float var1, float var2, float var3, float var4, int var5, int var6, float var7) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         try {
            Shader shader = Shader.makeLinearGradient(var1, var2, var1 + var3, var2 + var4, new int[]{var5, var6});

            try {
               GRADIENT_PAINT.setShader(shader).setColor(-1).setAlpha(255);
               if (var7 > 0.0F) {
                  canvas.drawRRect(RRect.makeXYWH(var1, var2, var3, var4, var7), GRADIENT_PAINT);
               } else {
                  canvas.drawRect(Rect.makeXYWH(var1, var2, var3, var4), GRADIENT_PAINT);
               }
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
            GRADIENT_PAINT.setShader(null).setAlpha(255);
         }
      }
   }

   public static void line(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6) {
      try {
         SHAPE_PAINT.setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(Math.max(0.1F, var5)).setColor(var6);
         canvas.drawLine(var1, var2, var3, var4, SHAPE_PAINT);
      } finally {
         SHAPE_PAINT.setMode(PaintMode.FILL).setStrokeWidth(1.0F);
      }
   }

   public static void outline(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, int var7) {
      try {
         SHAPE_PAINT.setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(Math.max(0.1F, var6)).setColor(var7);
         if (var5 > 0.0F) {
            canvas.drawRRect(RRect.makeXYWH(var1, var2, var3, var4, var5), SHAPE_PAINT);
         } else {
            canvas.drawRect(Rect.makeXYWH(var1, var2, var3, var4), SHAPE_PAINT);
         }
      } finally {
         SHAPE_PAINT.setMode(PaintMode.FILL).setStrokeWidth(1.0F);
      }
   }

   public static void fillPath(Canvas canvas, io.github.humbleui.skija.Path path, int var2) {
      SHAPE_PAINT.setAntiAlias(true).setColor(var2);
      canvas.drawPath(path, SHAPE_PAINT);
   }

   public static void dropShadowPath(Canvas canvas, io.github.humbleui.skija.Path path, float var2, int var3) {
      if (path != null && (var3 >>> 24 & 0xFF) != 0) {
         float var4 = Math.max(0.1F, var2 * 0.5F);

         try {
            ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(0.0F, 0.0F, var4, var4, var3);

            try {
               SHAPE_PAINT.setAntiAlias(true).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
               canvas.drawPath(path, SHAPE_PAINT);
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
            SHAPE_PAINT.setImageFilter(null).setAlpha(255);
         }
      }
   }

   public static void dropShadowRounded(Canvas canvas, float var1, float var2, float var3, float var4, float var5, float var6, float var7, int var8) {
      if (!(var3 <= 0.0F) && !(var4 <= 0.0F) && (var8 >>> 24 & 0xFF) != 0) {
         float var9 = Math.max(0.1F, var7 * 0.5F);

         try {
            ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(0.0F, var6, var9, var9, var8);

            try {
               SHAPE_PAINT.setAntiAlias(true).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
               canvas.drawRRect(RRect.makeXYWH(var1, var2, var3, var4, var5), SHAPE_PAINT);
            } catch (Throwable error2) {
               if (imageFilter != null) {
                  try {
                     imageFilter.close();
                  } catch (Throwable error) {
                     error2.addSuppressed(error);
                  }
               }

               throw error2;
            }

            if (imageFilter != null) {
               imageFilter.close();
            }
         } finally {
            SHAPE_PAINT.setImageFilter(null).setAlpha(255);
         }
      }
   }

   public static void glowLayer(Canvas canvas, float var1, float var2, float var3, float var4, float var5, int var6, Runnable action) {
      if (canvas != null && action != null && !(var3 <= 0.0F) && !(var4 <= 0.0F)) {
         float var8 = Math.max(1.0F, var5);
         int var9 = Math.max(1, Math.min(10, var6));
         float var10 = var8 * 1.75F;
         Rect rect = Rect.makeXYWH(
            var1 - var10, var2 - var10, var3 + var10 * 2.0F, var4 + var10 * 2.0F
         );
         int var12 = 70 + (var9 - 1) * 185 / 9;
         drawGlowPass(canvas, rect, Math.max(0.8F, var8 * 0.38F), var12, BlendMode.PLUS, action);
      }
   }

   private static void drawGlowPass(Canvas canvas, Rect rect, float var2, int var3, BlendMode blendMode, Runnable action) {
      ImageFilter imageFilter = ImageFilter.makeBlur(var2, var2, FilterTileMode.DECAL);

      try {
         Paint paint = new Paint().setImageFilter(imageFilter).setBlendMode(blendMode).setAlpha(Math.max(0, Math.min(255, var3)));

         try {
            int var8 = canvas.saveLayer(rect, paint);

            try {
               action.run();
            } finally {
               canvas.restoreToCount(var8);
            }
         } catch (Throwable error3) {
            if (paint != null) {
               try {
                  paint.close();
               } catch (Throwable error4) {
                  error3.addSuppressed(error4);
               }
            }

            throw error3;
         }

         if (paint != null) {
            paint.close();
         }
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
   }

   public static void text(Canvas canvas, String text2, float var2, float var3, float var4, int var5) {
      drawText(canvas, text2, var2, var3, var4, var5, false, 9.0F);
   }

   public static void boldText(Canvas canvas, String text2, float var2, float var3, float var4, int var5) {
      drawText(canvas, text2, var2, var3, var4, var5, true, 9.0F);
   }

   public static void text(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      drawText(canvas, text2, var2, var3, var4, var5, false, var6);
   }

   public static void text(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6, String text3) {
      drawText(canvas, text2, var2, var3, var4, var5, false, var6, text3);
   }

   public static void boldText(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      drawText(canvas, text2, var2, var3, var4, var5, true, var6);
   }

   public static void textShadow(Canvas canvas, String text2, float var2, float var3, float var4, int var5) {
      textShadow(canvas, text2, var2, var3, var4, var5, 9.0F);
   }

   public static void textShadow(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      float var7 = Math.max(0.6F, var6 / 9.0F);
      drawText(canvas, text2, var2 + var7, var3 + var7, var4, shadowColor(var5), false, var6);
      drawText(canvas, text2, var2, var3, var4, var5, false, var6);
   }

   public static void boldTextShadow(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      float var7 = Math.max(0.6F, var6 / 9.0F);
      drawText(canvas, text2, var2 + var7, var3 + var7, var4, shadowColor(var5), true, var6);
      drawText(canvas, text2, var2, var3, var4, var5, true, var6);
   }

   private static int shadowColor(int var0) {
      int var1 = var0 >>> 24 & 0xFF;
      int var2 = (var0 >> 16 & 0xFF) >> 2;
      int var3 = (var0 >> 8 & 0xFF) >> 2;
      int var4 = (var0 & 0xFF) >> 2;
      return var1 << 24 | var2 << 16 | var3 << 8 | var4;
   }

   public static float textWidth(String text2) {
      return textWidth(text2, 9.0F);
   }

   public static float boldTextWidth(String text2) {
      return boldTextWidth(text2, 9.0F);
   }

   public static float textWidth(String text2, float var1) {
      return textWidthWithFallback(text2, var1, effectiveFontName(), false);
   }

   public static float textWidthWithFallback(String text2, float var1) {
      return textWidthWithFallback(text2, var1, effectiveFontName());
   }

   public static float textWidthWithFallback(String text3, float var1, String text2) {
      return textWidthWithFallback(text3, var1, text2, false);
   }

   private static float textWidthWithFallback(String text4, float var1, String text3, boolean var3) {
      String text2 = text4 == null ? "" : text4;
      if (text2.isEmpty()) {
         return 0.0F;
      }

      Font font3 = font(var3, var1, text3);
      Font font2 = fallbackFont(var1);
      if (!needsFallback(text2, font3, font2)) {
         return font3.measureTextWidth(text2);
      }

      float var7 = 0.0F;

      for (SkijaUi.TextRun textRun : fallbackRuns(text2, font3, font2)) {
         var7 += textRun.font().measureTextWidth(textRun.text());
      }

      return var7;
   }

   public static float textWidth(String text3, float var1, String text2) {
      return textWidthWithFallback(text3, var1, text2, false);
   }

   public static float boldTextWidth(String text2, float var1) {
      return textWidthWithFallback(text2, var1, effectiveFontName(), true);
   }

   public static void textWithFallback(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      textWithFallback(canvas, text2, var2, var3, var4, var5, var6, effectiveFontName());
   }

   public static void textWithFallback(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6, String text3) {
      drawTextWithFallback(canvas, text2, var2, var3, var4, var5, var6, text3);
   }

   public static void textShadowWithFallback(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6) {
      textShadowWithFallback(canvas, text2, var2, var3, var4, var5, var6, effectiveFontName());
   }

   public static void textShadowWithFallback(Canvas canvas, String text3, float var2, float var3, float var4, int var5, float var6, String text2) {
      float var8 = Math.max(0.6F, var6 / 9.0F);
      drawTextWithFallback(canvas, text3, var2 + var8, var3 + var8, var4, shadowColor(var5), var6, text2);
      drawTextWithFallback(canvas, text3, var2, var3, var4, var5, var6, text2);
   }

   public static void textShadow(Canvas canvas, String text3, float var2, float var3, float var4, int var5, float var6, String text2) {
      float var8 = Math.max(0.6F, var6 / 9.0F);
      drawText(canvas, text3, var2 + var8, var3 + var8, var4, shadowColor(var5), false, var6, text2);
      drawText(canvas, text3, var2, var3, var4, var5, false, var6, text2);
   }

   public static synchronized List<String> availableFontNames() {
      ensureImportedFontsLoaded();
      ArrayList list = new ArrayList(IMPORTED_TYPEFACES.size() + 1);
      list.add("Client");
      list.addAll(IMPORTED_TYPEFACES.keySet());
      return List.copyOf(list);
   }

   public static synchronized void selectFont(String text2) {
      ensureImportedFontsLoaded();
      String text3 = resolveFontName(text2);
      if (!activeFont.equals(text3)) {
         activeFont = text3;
      }
   }

   public static void withFont(String text2, Runnable action) {
      String text3 = FONT_OVERRIDE.get();
      FONT_OVERRIDE.set(text2);

      try {
         action.run();
      } finally {
         if (text3 == null) {
            FONT_OVERRIDE.remove();
         } else {
            FONT_OVERRIDE.set(text3);
         }
      }
   }

   public static synchronized Path fontDirectory() throws IOException {
      Path path = Setsuna.mc().gameDirectory.toPath().resolve("Evelyncfg/visual").resolve("fonts");
      Files.createDirectories(path);
      return path;
   }

   public static synchronized String importFont(Path path2) throws IOException {
      if (path2 != null && Files.isRegularFile(path2) && isFontFile(path2)) {
         long var1 = Files.size(path2);
         if (var1 > 0L && var1 <= 67108864L) {
            Path path = fontDirectory().resolve(path2.getFileName().toString());
            boolean var4 = Files.exists(path) && Files.isSameFile(path2, path);
            if (!var4) {
               Files.copy(path2, path, StandardCopyOption.REPLACE_EXISTING);
            }

            reloadImportedFonts();

            for (Entry entry : IMPORTED_FILES.entrySet()) {
               if (((Path)entry.getValue()).equals(path.toAbsolutePath().normalize())) {
                  return (String)entry.getKey();
               }
            }

            if (!var4) {
               Files.deleteIfExists(path);
            }

            throw new IOException("Skija could not load this font");
         } else {
            throw new IOException("Font file has an invalid size");
         }
      } else {
         throw new IOException("Only .ttf, .otf and .ttc files can be imported");
      }
   }

   public static synchronized void reloadImportedFonts() {
      retireTextFontResources();
      RETIRED_IMPORTED_TYPEFACES.addAll(IMPORTED_TYPEFACES.values());
      IMPORTED_TYPEFACES.clear();
      IMPORTED_FILES.clear();
      importedFontsLoaded = true;

      Path path;
      try {
         path = fontDirectory();
      } catch (IOException error) {
         Setsuna.LOGGER.warn("Could not create the imported font directory", error);
         activeFont = "Client";
         return;
      }

      try (Stream<Path> stream = Files.list(path)) {
         stream.filter(var0x -> Files.isRegularFile(var0x))
            .filter(SkijaUi::isFontFile)
            .sorted(Comparator.comparing(var0x -> var0x.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
            .forEach(SkijaUi::loadImportedTypeface);
      } catch (IOException error2) {
         Setsuna.LOGGER.warn("Could not inspect imported fonts in {}", path, error2);
      }

      activeFont = resolveFontName(activeFont);
   }

   public static void icon(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6, SkijaUi.IconSet iconSet) {
      Font font2 = iconFont(iconSet, var6);
      FontMetrics fontMetrics = font2.getMetrics();
      float var10 = fontMetrics.getDescent() - fontMetrics.getAscent();
      float var11 = var3 + (var4 - var10) * 0.5F - fontMetrics.getAscent();
      TEXT_PAINT.setColor(var5);
      canvas.drawString(text2 == null ? "" : text2, var2, var11, font2, TEXT_PAINT);
   }

   public static float iconWidth(String text2, float var1, SkijaUi.IconSet iconSet) {
      return iconFont(iconSet, var1).measureTextWidth(text2 == null ? "" : text2);
   }

   public static synchronized void close() {
      closeTextFonts();
      TEXT_FALLBACK_FONTS.values().forEach(Managed::close);
      TEXT_FALLBACK_FONTS.clear();
      TRITIUM_CONTROLS_FONTS.values().forEach(Managed::close);
      TRITIUM_MUSIC_FONTS.values().forEach(Managed::close);
      CLIENT_ICON_FONTS.values().forEach(Managed::close);
      LUCIDE_ICON_FONTS.values().forEach(Managed::close);
      TRITIUM_CONTROLS_FONTS.clear();
      TRITIUM_MUSIC_FONTS.clear();
      CLIENT_ICON_FONTS.clear();
      LUCIDE_ICON_FONTS.clear();
      releaseRetiredFontResources();
      IMPORTED_TYPEFACES.values().forEach(Managed::close);
      IMPORTED_TYPEFACES.clear();
      IMPORTED_FILES.clear();
      if (REGULAR_TYPEFACE != null) {
         REGULAR_TYPEFACE.close();
      }

      if (BOLD_TYPEFACE != null) {
         BOLD_TYPEFACE.close();
      }

      if (TEXT_FALLBACK_TYPEFACE != null) {
         TEXT_FALLBACK_TYPEFACE.close();
      }

      if (TRITIUM_CONTROLS_TYPEFACE != null) {
         TRITIUM_CONTROLS_TYPEFACE.close();
      }

      if (TRITIUM_MUSIC_TYPEFACE != null) {
         TRITIUM_MUSIC_TYPEFACE.close();
      }

      if (CLIENT_ICONS_TYPEFACE != null) {
         CLIENT_ICONS_TYPEFACE.close();
      }

      if (LUCIDE_ICONS_TYPEFACE != null) {
         LUCIDE_ICONS_TYPEFACE.close();
      }

      SHAPE_PAINT.close();
      TEXT_PAINT.close();
   }

   private static void drawText(Canvas canvas, String text2, float var2, float var3, float var4, int var5, boolean var6, float var7) {
      drawText(canvas, text2, var2, var3, var4, var5, var6, var7, effectiveFontName());
   }

   private static void drawText(Canvas canvas, String text2, float var2, float var3, float var4, int var5, boolean var6, float var7, String text3) {
      drawTextWithFallback(canvas, text2, var2, var3, var4, var5, var7, text3, var6);
   }

   private static void drawTextWithFallback(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6, String text3) {
      drawTextWithFallback(canvas, text2, var2, var3, var4, var5, var6, text3, false);
   }

   private static void drawTextWithFallback(Canvas canvas, String text2, float var2, float var3, float var4, int var5, float var6, String text4, boolean var8) {
      String text3 = text2 == null ? "" : text2;
      if (!text3.isEmpty()) {
         Font font3 = font(var8, var6, text4);
         Font font2 = fallbackFont(var6);
         if (!needsFallback(text3, font3, font2)) {
            drawTextRun(canvas, text3, var2, var3, var4, var5, font3);
         } else {
            float var12 = var2;

            for (SkijaUi.TextRun textRun : fallbackRuns(text3, font3, font2)) {
               drawTextRun(canvas, textRun.text(), var12, var3, var4, var5, textRun.font());
               var12 += textRun.font().measureTextWidth(textRun.text());
            }
         }
      }
   }

   private static void drawTextRun(Canvas canvas, String text2, float var2, float var3, float var4, int var5, Font font2) {
      FontMetrics fontMetrics = font2.getMetrics();
      float var8 = fontMetrics.getDescent() - fontMetrics.getAscent();
      float var9 = var3 + (var4 - var8) * 0.5F - fontMetrics.getAscent();
      TEXT_PAINT.setColor(var5);
      canvas.drawString(text2, var2, var9, font2, TEXT_PAINT);
   }

   private static List<SkijaUi.TextRun> fallbackRuns(String text2, Font font2, Font font5) {
      ArrayList list = new ArrayList();
      StringBuilder builder = new StringBuilder();
      Font font4 = null;
      int var6 = 0;

      while (var6 < text2.length()) {
         int var7 = text2.codePointAt(var6);
         Font font3 = selectFont(var7, font2, font5);
         if (font4 != null && font4 != font3) {
            list.add(new SkijaUi.TextRun(builder.toString(), font4));
            builder.setLength(0);
         }

         font4 = font3;
         builder.appendCodePoint(var7);
         var6 += Character.charCount(var7);
      }

      if (!builder.isEmpty()) {
         list.add(new SkijaUi.TextRun(builder.toString(), font4));
      }

      return list;
   }

   private static boolean needsFallback(String text2, Font font2, Font font3) {
      int var3 = 0;

      while (var3 < text2.length()) {
         int var4 = text2.codePointAt(var3);
         if (selectFont(var4, font2, font3) != font2) {
            return true;
         }

         var3 += Character.charCount(var4);
      }

      return false;
   }

   private static Font selectFont(int var0, Font font3, Font font2) {
      if (!isCjkCodePoint(var0) && font3.getUTF32Glyph(var0) != 0) {
         return font3;
      } else {
         return font2.getUTF32Glyph(var0) != 0 ? font2 : font3;
      }
   }

   private static boolean isCjkCodePoint(int var0) {
      return var0 >= 11904 && var0 <= 42191
         || var0 >= 44032 && var0 <= 55215
         || var0 >= 63744 && var0 <= 64255
         || var0 >= 65072 && var0 <= 65103
         || var0 >= 65280 && var0 <= 65519
         || var0 >= 131072 && var0 <= 201551;
   }

   private static Font font(boolean var0, float var1) {
      return font(var0, var1, effectiveFontName());
   }

   private static String effectiveFontName() {
      String text2 = FONT_OVERRIDE.get();
      return text2 == null ? activeFont : text2;
   }

   private static synchronized Font font(boolean var0, float var1, String text2) {
      ensureImportedFontsLoaded();
      float var3 = Math.max(1.0F, var1);
      String text3 = resolveFontName(text2 == null ? activeFont : text2);
      SkijaUi.FontKey fontKey = new SkijaUi.FontKey(text3, var0, Float.floatToIntBits(var3));
      return TEXT_FONTS.computeIfAbsent(fontKey, var3x -> {
         Typeface var4x = IMPORTED_TYPEFACES.get(text3);
         Typeface var5x = var4x != null ? var4x : (var0 ? BOLD_TYPEFACE : REGULAR_TYPEFACE);
         return createFont(var5x, var3);
      });
   }

   private static void ensureImportedFontsLoaded() {
      if (!importedFontsLoaded) {
         reloadImportedFonts();
      }
   }

   private static String resolveFontName(String text3) {
      if (text3 != null) {
         if ("Client".equalsIgnoreCase(text3)) {
            return "Client";
         }

         for (String text2 : IMPORTED_TYPEFACES.keySet()) {
            if (text2.equalsIgnoreCase(text3)) {
               return text2;
            }
         }
      }

      return "Client";
   }

   private static void loadImportedTypeface(Path path) {
      try {
         Data data = Data.makeFromBytes(Files.readAllBytes(path));

         label57: {
            try {
               Typeface typeface = FontMgr.getDefault().makeFromData(data);
               if (typeface == null) {
                  break label57;
               }

               String text2 = displayFontName(path);
               if (IMPORTED_TYPEFACES.containsKey(text2)) {
                  text2 = path.getFileName().toString();
               }

               IMPORTED_TYPEFACES.put(text2, typeface);
               IMPORTED_FILES.put(text2, path.toAbsolutePath().normalize());
            } catch (Throwable error) {
               if (data != null) {
                  try {
                     data.close();
                  } catch (Throwable error3) {
                     error.addSuppressed(error3);
                  }
               }

               throw error;
            }

            if (data != null) {
               data.close();
            }

            return;
         }

         if (data != null) {
            data.close();
         }
      } catch (Exception error2) {
         Setsuna.LOGGER.warn("Skipping invalid imported font {}", path, error2);
      }
   }

   private static boolean isFontFile(Path path) {
      String text2 = path.getFileName().toString().toLowerCase(Locale.ROOT);
      return text2.endsWith(".ttf") || text2.endsWith(".otf") || text2.endsWith(".ttc");
   }

   private static String displayFontName(Path path) {
      String text2 = path.getFileName().toString();
      int var2 = text2.lastIndexOf(46);
      return var2 > 0 ? text2.substring(0, var2) : text2;
   }

   private static void closeTextFonts() {
      TEXT_FONTS.values().forEach(Managed::close);
      TEXT_FONTS.clear();
   }

   private static void retireTextFontResources() {
      RETIRED_TEXT_FONTS.addAll(TEXT_FONTS.values());
      TEXT_FONTS.clear();
      RETIRED_TEXT_FONTS.addAll(TEXT_FALLBACK_FONTS.values());
      TEXT_FALLBACK_FONTS.clear();
   }

   static synchronized void releaseRetiredFontResources() {
      RETIRED_TEXT_FONTS.forEach(Managed::close);
      RETIRED_TEXT_FONTS.clear();
      RETIRED_IMPORTED_TYPEFACES.forEach(Managed::close);
      RETIRED_IMPORTED_TYPEFACES.clear();
   }

   private static Font iconFont(SkijaUi.IconSet iconSet, float var1) {
      float var2 = Math.max(1.0F, var1);
      int var3 = Float.floatToIntBits(var2);

      Map<Integer, Font> map = switch (iconSet) {
         case TRITIUM_CONTROLS -> TRITIUM_CONTROLS_FONTS;
         case TRITIUM_MUSIC -> TRITIUM_MUSIC_FONTS;
         case CLIENT_ICONS -> CLIENT_ICON_FONTS;
         case LUCIDE -> LUCIDE_ICON_FONTS;
      };

      Typeface typeface;
      Typeface typeface2 = typeface = switch (iconSet) {
         case TRITIUM_CONTROLS -> TRITIUM_CONTROLS_TYPEFACE;
         case TRITIUM_MUSIC -> TRITIUM_MUSIC_TYPEFACE;
         case CLIENT_ICONS -> CLIENT_ICONS_TYPEFACE;
         case LUCIDE -> LUCIDE_ICONS_TYPEFACE;
      };
      return map.computeIfAbsent(var3, var2x -> createFont(typeface, var2));
   }

   private static Font createFont(Typeface typeface, float var1) {
      Font font2 = typeface == null ? new Font() : new Font(typeface, var1);
      return font2.setSize(var1).setSubpixel(false).setBaselineSnapped(true).setHinting(FontHinting.NORMAL).setEdging(FontEdging.ANTI_ALIAS);
   }

   private static Font fallbackFont(float var0) {
      float var1 = Math.max(1.0F, var0);
      int var2 = Float.floatToIntBits(var1);
      return TEXT_FALLBACK_FONTS.computeIfAbsent(var2, var1x -> createFont(TEXT_FALLBACK_TYPEFACE, var1));
   }

   private static Typeface loadTypeface(String text2, FontStyle fontStyle) {
      try (InputStream inputStream = SkijaUi.class.getResourceAsStream(text2)) {
         if (inputStream != null) {
            Data data = Data.makeFromBytes(inputStream.readAllBytes());

            label89: {
               Typeface typeface2;
               try {
                  Typeface typeface = FontMgr.getDefault().makeFromData(data);
                  if (typeface == null) {
                     break label89;
                  }

                  typeface2 = typeface;
               } catch (Throwable error3) {
                  if (data != null) {
                     try {
                        data.close();
                     } catch (Throwable error) {
                        error3.addSuppressed(error);
                     }
                  }

                  throw error3;
               }

               if (data != null) {
                  data.close();
               }

               return typeface2;
            }

            if (data != null) {
               data.close();
               return findTypeface(fontStyle);
            }
         }

         return findTypeface(fontStyle);
      } catch (Exception error2) {
         return findTypeface(fontStyle);
      }
   }

   private static Typeface findTypeface(FontStyle fontStyle) {
      FontMgr fontMgr = FontMgr.getDefault();

      for (String text2 : FONT_FAMILIES) {
         Typeface typeface = fontMgr.matchFamilyStyle(text2, fontStyle);
         if (typeface != null) {
            return typeface;
         }
      }

      return null;
   }

   public static void prepareTypefaces() {
   }

   private record FontKey(String name, boolean bold, int sizeBits) {
   }

   public enum IconSet {
      TRITIUM_CONTROLS,
      TRITIUM_MUSIC,
      CLIENT_ICONS,
      LUCIDE;
   }

   private record TextRun(String text, Font font) {
   }
}
