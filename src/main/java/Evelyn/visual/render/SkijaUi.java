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

   public static void fill(Canvas canvas, float x, float y, float width, float height, int color) {
      SHAPE_PAINT.setAntiAlias(false).setColor(color);
      canvas.drawRect(Rect.makeXYWH(x, y, width, height), SHAPE_PAINT);
   }

   public static void rounded(Canvas canvas, float x, float y, float width, float height, float radius, int color) {
      SHAPE_PAINT.setAntiAlias(true).setColor(color);
      canvas.drawRRect(RRect.makeXYWH(x, y, width, height, radius), SHAPE_PAINT);
   }

   public static void gradient(Canvas canvas, float x, float y, float width, float height, int startColor, int endColor, boolean vertical, float radius) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         float endX = vertical ? x : x + width;
         float endY = vertical ? y + height : y;

         try {
            Shader shader = Shader.makeLinearGradient(x, y, endX, endY, new int[]{startColor, endColor});

            try {
               GRADIENT_PAINT.setShader(shader).setColor(-1).setAlpha(255);
               if (radius > 0.0F) {
                  canvas.drawRRect(RRect.makeXYWH(x, y, width, height, radius), GRADIENT_PAINT);
               } else {
                  canvas.drawRect(Rect.makeXYWH(x, y, width, height), GRADIENT_PAINT);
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

   public static void gradientDiagonal(Canvas canvas, float x, float y, float width, float height, int startColor, int endColor, float radius) {
      if (!(width <= 0.0F) && !(height <= 0.0F)) {
         try {
            Shader shader = Shader.makeLinearGradient(x, y, x + width, y + height, new int[]{startColor, endColor});

            try {
               GRADIENT_PAINT.setShader(shader).setColor(-1).setAlpha(255);
               if (radius > 0.0F) {
                  canvas.drawRRect(RRect.makeXYWH(x, y, width, height, radius), GRADIENT_PAINT);
               } else {
                  canvas.drawRect(Rect.makeXYWH(x, y, width, height), GRADIENT_PAINT);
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

   public static void line(Canvas canvas, float x1, float y1, float x2, float y2, float thickness, int color) {
      try {
         SHAPE_PAINT.setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(Math.max(0.1F, thickness)).setColor(color);
         canvas.drawLine(x1, y1, x2, y2, SHAPE_PAINT);
      } finally {
         SHAPE_PAINT.setMode(PaintMode.FILL).setStrokeWidth(1.0F);
      }
   }

   public static void outline(Canvas canvas, float x, float y, float width, float height, float radius, float thickness, int color) {
      try {
         SHAPE_PAINT.setAntiAlias(true).setMode(PaintMode.STROKE).setStrokeWidth(Math.max(0.1F, thickness)).setColor(color);
         if (radius > 0.0F) {
            canvas.drawRRect(RRect.makeXYWH(x, y, width, height, radius), SHAPE_PAINT);
         } else {
            canvas.drawRect(Rect.makeXYWH(x, y, width, height), SHAPE_PAINT);
         }
      } finally {
         SHAPE_PAINT.setMode(PaintMode.FILL).setStrokeWidth(1.0F);
      }
   }

   public static void fillPath(Canvas canvas, io.github.humbleui.skija.Path path, int color) {
      SHAPE_PAINT.setAntiAlias(true).setColor(color);
      canvas.drawPath(path, SHAPE_PAINT);
   }

   public static void dropShadowPath(Canvas canvas, io.github.humbleui.skija.Path path, float blurRadius, int color) {
      if (path != null && (color >>> 24 & 0xFF) != 0) {
         float sigma = Math.max(0.1F, blurRadius * 0.5F);

         try {
            ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(0.0F, 0.0F, sigma, sigma, color);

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

   public static void dropShadowRounded(Canvas canvas, float x, float y, float width, float height, float radius, float offsetY, float blurRadius, int color) {
      if (!(width <= 0.0F) && !(height <= 0.0F) && (color >>> 24 & 0xFF) != 0) {
         float sigma = Math.max(0.1F, blurRadius * 0.5F);

         try {
            ImageFilter imageFilter = ImageFilter.makeDropShadowOnly(0.0F, offsetY, sigma, sigma, color);

            try {
               SHAPE_PAINT.setAntiAlias(true).setImageFilter(imageFilter).setColor(-1).setAlpha(255);
               canvas.drawRRect(RRect.makeXYWH(x, y, width, height, radius), SHAPE_PAINT);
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

   public static void glowLayer(Canvas canvas, float x, float y, float width, float height, float glowRadius, int glowStrength, Runnable action) {
      if (canvas != null && action != null && !(width <= 0.0F) && !(height <= 0.0F)) {
         float radius = Math.max(1.0F, glowRadius);
         int strength = Math.max(1, Math.min(10, glowStrength));
         float padding = radius * 1.75F;
         Rect rect = Rect.makeXYWH(
            x - padding, y - padding, width + padding * 2.0F, height + padding * 2.0F
         );
         int alpha = 70 + (strength - 1) * 185 / 9;
         drawGlowPass(canvas, rect, Math.max(0.8F, radius * 0.38F), alpha, BlendMode.PLUS, action);
      }
   }

   private static void drawGlowPass(Canvas canvas, Rect rect, float blurSigma, int alpha, BlendMode blendMode, Runnable action) {
      ImageFilter imageFilter = ImageFilter.makeBlur(blurSigma, blurSigma, FilterTileMode.DECAL);

      try {
         Paint paint = new Paint().setImageFilter(imageFilter).setBlendMode(blendMode).setAlpha(Math.max(0, Math.min(255, alpha)));

         try {
            int saveToken = canvas.saveLayer(rect, paint);

            try {
               action.run();
            } finally {
               canvas.restoreToCount(saveToken);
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

   public static void text(Canvas canvas, String text2, float x, float y, float height, int color) {
      drawText(canvas, text2, x, y, height, color, false, 9.0F);
   }

   public static void boldText(Canvas canvas, String text2, float x, float y, float height, int color) {
      drawText(canvas, text2, x, y, height, color, true, 9.0F);
   }

   public static void text(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      drawText(canvas, text2, x, y, height, color, false, fontSize);
   }

   public static void text(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize, String text3) {
      drawText(canvas, text2, x, y, height, color, false, fontSize, text3);
   }

   public static void boldText(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      drawText(canvas, text2, x, y, height, color, true, fontSize);
   }

   public static void textShadow(Canvas canvas, String text2, float x, float y, float height, int color) {
      textShadow(canvas, text2, x, y, height, color, 9.0F);
   }

   public static void textShadow(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      float shadowOffset = Math.max(0.6F, fontSize / 9.0F);
      drawText(canvas, text2, x + shadowOffset, y + shadowOffset, height, shadowColor(color), false, fontSize);
      drawText(canvas, text2, x, y, height, color, false, fontSize);
   }

   public static void boldTextShadow(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      float shadowOffset = Math.max(0.6F, fontSize / 9.0F);
      drawText(canvas, text2, x + shadowOffset, y + shadowOffset, height, shadowColor(color), true, fontSize);
      drawText(canvas, text2, x, y, height, color, true, fontSize);
   }

   private static int shadowColor(int color) {
      int alpha = color >>> 24 & 0xFF;
      int red = (color >> 16 & 0xFF) >> 2;
      int green = (color >> 8 & 0xFF) >> 2;
      int blue = (color & 0xFF) >> 2;
      return alpha << 24 | red << 16 | green << 8 | blue;
   }

   public static float textWidth(String text2) {
      return textWidth(text2, 9.0F);
   }

   public static float boldTextWidth(String text2) {
      return boldTextWidth(text2, 9.0F);
   }

   public static float textWidth(String text2, float fontSize) {
      return textWidthWithFallback(text2, fontSize, effectiveFontName(), false);
   }

   public static float textWidthWithFallback(String text2, float fontSize) {
      return textWidthWithFallback(text2, fontSize, effectiveFontName());
   }

   public static float textWidthWithFallback(String text3, float fontSize, String text2) {
      return textWidthWithFallback(text3, fontSize, text2, false);
   }

   private static float textWidthWithFallback(String text4, float fontSize, String text3, boolean bold) {
      String text2 = text4 == null ? "" : text4;
      if (text2.isEmpty()) {
         return 0.0F;
      }

      Font font3 = font(bold, fontSize, text3);
      Font font2 = fallbackFont(fontSize);
      if (!needsFallback(text2, font3, font2)) {
         return font3.measureTextWidth(text2);
      }

      float totalWidth = 0.0F;

      for (SkijaUi.TextRun textRun : fallbackRuns(text2, font3, font2)) {
         totalWidth += textRun.font().measureTextWidth(textRun.text());
      }

      return totalWidth;
   }

   public static float textWidth(String text3, float fontSize, String text2) {
      return textWidthWithFallback(text3, fontSize, text2, false);
   }

   public static float boldTextWidth(String text2, float fontSize) {
      return textWidthWithFallback(text2, fontSize, effectiveFontName(), true);
   }

   public static void textWithFallback(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      textWithFallback(canvas, text2, x, y, height, color, fontSize, effectiveFontName());
   }

   public static void textWithFallback(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize, String text3) {
      drawTextWithFallback(canvas, text2, x, y, height, color, fontSize, text3);
   }

   public static void textShadowWithFallback(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize) {
      textShadowWithFallback(canvas, text2, x, y, height, color, fontSize, effectiveFontName());
   }

   public static void textShadowWithFallback(Canvas canvas, String text3, float x, float y, float height, int color, float fontSize, String text2) {
      float shadowOffset = Math.max(0.6F, fontSize / 9.0F);
      drawTextWithFallback(canvas, text3, x + shadowOffset, y + shadowOffset, height, shadowColor(color), fontSize, text2);
      drawTextWithFallback(canvas, text3, x, y, height, color, fontSize, text2);
   }

   public static void textShadow(Canvas canvas, String text3, float x, float y, float height, int color, float fontSize, String text2) {
      float shadowOffset = Math.max(0.6F, fontSize / 9.0F);
      drawText(canvas, text3, x + shadowOffset, y + shadowOffset, height, shadowColor(color), false, fontSize, text2);
      drawText(canvas, text3, x, y, height, color, false, fontSize, text2);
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
         long fileSize = Files.size(path2);
         if (fileSize > 0L && fileSize <= 67108864L) {
            Path path = fontDirectory().resolve(path2.getFileName().toString());
            boolean sameFile = Files.exists(path) && Files.isSameFile(path2, path);
            if (!sameFile) {
               Files.copy(path2, path, StandardCopyOption.REPLACE_EXISTING);
            }

            reloadImportedFonts();

            for (Entry entry : IMPORTED_FILES.entrySet()) {
               if (((Path)entry.getValue()).equals(path.toAbsolutePath().normalize())) {
                  return (String)entry.getKey();
               }
            }

            if (!sameFile) {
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
         stream.filter(fontPath -> Files.isRegularFile(fontPath))
            .filter(SkijaUi::isFontFile)
            .sorted(Comparator.comparing(listedPath -> listedPath.getFileName().toString(), String.CASE_INSENSITIVE_ORDER))
            .forEach(SkijaUi::loadImportedTypeface);
      } catch (IOException error2) {
         Setsuna.LOGGER.warn("Could not inspect imported fonts in {}", path, error2);
      }

      activeFont = resolveFontName(activeFont);
   }

   public static void icon(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize, SkijaUi.IconSet iconSet) {
      Font font2 = iconFont(iconSet, fontSize);
      FontMetrics fontMetrics = font2.getMetrics();
      float ascent = fontMetrics.getDescent() - fontMetrics.getAscent();
      float ascent2 = y + (height - ascent) * 0.5F - fontMetrics.getAscent();
      TEXT_PAINT.setColor(color);
      canvas.drawString(text2 == null ? "" : text2, x, ascent2, font2, TEXT_PAINT);
   }

   public static float iconWidth(String text2, float fontSize, SkijaUi.IconSet iconSet) {
      return iconFont(iconSet, fontSize).measureTextWidth(text2 == null ? "" : text2);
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

   private static void drawText(Canvas canvas, String text2, float x, float y, float height, int color, boolean bold, float fontSize) {
      drawText(canvas, text2, x, y, height, color, bold, fontSize, effectiveFontName());
   }

   private static void drawText(Canvas canvas, String text2, float x, float y, float height, int color, boolean bold, float fontSize, String text3) {
      drawTextWithFallback(canvas, text2, x, y, height, color, fontSize, text3, bold);
   }

   private static void drawTextWithFallback(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize, String text3) {
      drawTextWithFallback(canvas, text2, x, y, height, color, fontSize, text3, false);
   }

   private static void drawTextWithFallback(Canvas canvas, String text2, float x, float y, float height, int color, float fontSize, String text4, boolean bold) {
      String text3 = text2 == null ? "" : text2;
      if (!text3.isEmpty()) {
         Font font3 = font(bold, fontSize, text4);
         Font font2 = fallbackFont(fontSize);
         if (!needsFallback(text3, font3, font2)) {
            drawTextRun(canvas, text3, x, y, height, color, font3);
         } else {
            float cursorX = x;

            for (SkijaUi.TextRun textRun : fallbackRuns(text3, font3, font2)) {
               drawTextRun(canvas, textRun.text(), cursorX, y, height, color, textRun.font());
               cursorX += textRun.font().measureTextWidth(textRun.text());
            }
         }
      }
   }

   private static void drawTextRun(Canvas canvas, String text2, float x, float y, float height, int color, Font font2) {
      FontMetrics fontMetrics = font2.getMetrics();
      float ascent = fontMetrics.getDescent() - fontMetrics.getAscent();
      float ascent2 = y + (height - ascent) * 0.5F - fontMetrics.getAscent();
      TEXT_PAINT.setColor(color);
      canvas.drawString(text2, x, ascent2, font2, TEXT_PAINT);
   }

   private static List<SkijaUi.TextRun> fallbackRuns(String text2, Font font2, Font font5) {
      ArrayList list = new ArrayList();
      StringBuilder builder = new StringBuilder();
      Font font4 = null;
      int index = 0;

      while (index < text2.length()) {
         int codePoint = text2.codePointAt(index);
         Font font3 = selectFont(codePoint, font2, font5);
         if (font4 != null && font4 != font3) {
            list.add(new SkijaUi.TextRun(builder.toString(), font4));
            builder.setLength(0);
         }

         font4 = font3;
         builder.appendCodePoint(codePoint);
         index += Character.charCount(codePoint);
      }

      if (!builder.isEmpty()) {
         list.add(new SkijaUi.TextRun(builder.toString(), font4));
      }

      return list;
   }

   private static boolean needsFallback(String text2, Font font2, Font font3) {
      int index = 0;

      while (index < text2.length()) {
         int codePoint = text2.codePointAt(index);
         if (selectFont(codePoint, font2, font3) != font2) {
            return true;
         }

         index += Character.charCount(codePoint);
      }

      return false;
   }

   private static Font selectFont(int codePoint, Font font3, Font font2) {
      if (!isCjkCodePoint(codePoint) && font3.getUTF32Glyph(codePoint) != 0) {
         return font3;
      } else {
         return font2.getUTF32Glyph(codePoint) != 0 ? font2 : font3;
      }
   }

   private static boolean isCjkCodePoint(int codePoint) {
      return codePoint >= 11904 && codePoint <= 42191
         || codePoint >= 44032 && codePoint <= 55215
         || codePoint >= 63744 && codePoint <= 64255
         || codePoint >= 65072 && codePoint <= 65103
         || codePoint >= 65280 && codePoint <= 65519
         || codePoint >= 131072 && codePoint <= 201551;
   }

   private static Font font(boolean bold, float fontSize) {
      return font(bold, fontSize, effectiveFontName());
   }

   private static String effectiveFontName() {
      String text2 = FONT_OVERRIDE.get();
      return text2 == null ? activeFont : text2;
   }

   private static synchronized Font font(boolean bold, float fontSize, String text2) {
      ensureImportedFontsLoaded();
      float clampedSize = Math.max(1.0F, fontSize);
      String text3 = resolveFontName(text2 == null ? activeFont : text2);
      SkijaUi.FontKey fontKey = new SkijaUi.FontKey(text3, bold, Float.floatToIntBits(clampedSize));
      return TEXT_FONTS.computeIfAbsent(fontKey, cacheKey -> {
         Typeface importedTypeface = IMPORTED_TYPEFACES.get(text3);
         Typeface selectedTypeface = importedTypeface != null ? importedTypeface : (bold ? BOLD_TYPEFACE : REGULAR_TYPEFACE);
         return createFont(selectedTypeface, clampedSize);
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
      try (Data data = Data.makeFromBytes(Files.readAllBytes(path))) {
         Typeface typeface = FontMgr.getDefault().makeFromData(data);
         if (typeface == null) {
            return;
         }

         String text2 = displayFontName(path);
         if (IMPORTED_TYPEFACES.containsKey(text2)) {
            text2 = path.getFileName().toString();
         }

         IMPORTED_TYPEFACES.put(text2, typeface);
         IMPORTED_FILES.put(text2, path.toAbsolutePath().normalize());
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
      int dotIndex = text2.lastIndexOf(46);
      return dotIndex > 0 ? text2.substring(0, dotIndex) : text2;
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

   private static Font iconFont(SkijaUi.IconSet iconSet, float fontSize) {
      float clampedSize = Math.max(1.0F, fontSize);
      int sizeKey = Float.floatToIntBits(clampedSize);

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
      return map.computeIfAbsent(sizeKey, iconSizeKey -> createFont(typeface, clampedSize));
   }

   private static Font createFont(Typeface typeface, float fontSize) {
      Font font2 = typeface == null ? new Font() : new Font(typeface, fontSize);
      return font2.setSize(fontSize).setSubpixel(false).setBaselineSnapped(true).setHinting(FontHinting.NORMAL).setEdging(FontEdging.ANTI_ALIAS);
   }

   private static Font fallbackFont(float fontSize) {
      float clampedSize = Math.max(1.0F, fontSize);
      int sizeKey = Float.floatToIntBits(clampedSize);
      return TEXT_FALLBACK_FONTS.computeIfAbsent(sizeKey, fallbackSizeKey -> createFont(TEXT_FALLBACK_TYPEFACE, clampedSize));
   }

   private static Typeface loadTypeface(String text2, FontStyle fontStyle) {
      try (InputStream inputStream = SkijaUi.class.getResourceAsStream(text2)) {
         if (inputStream != null) {
            try (Data data = Data.makeFromBytes(inputStream.readAllBytes())) {
               Typeface typeface = FontMgr.getDefault().makeFromData(data);
               if (typeface != null) {
                  return typeface;
               }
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
