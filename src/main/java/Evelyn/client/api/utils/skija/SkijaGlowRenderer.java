package Evelyn.client.api.utils.skija;

import Evelyn.api.core.impl.FontManager;
import Evelyn.api.gui.fonts.FontRenderer;
import Evelyn.api.utils.win.CpuFeatures;
import Evelyn.client.api.utils.render.TextureUploads;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import org.jetbrains.skija.Canvas;
import org.jetbrains.skija.Data;
import org.jetbrains.skija.EncodedImageFormat;
import org.jetbrains.skija.FilterTileMode;
import org.jetbrains.skija.Font;
import org.jetbrains.skija.FontEdging;
import org.jetbrains.skija.FontMetrics;
import org.jetbrains.skija.FontVariation;
import org.jetbrains.skija.Image;
import org.jetbrains.skija.ImageFilter;
import org.jetbrains.skija.Paint;
import org.jetbrains.skija.PaintMode;
import org.jetbrains.skija.PaintStrokeCap;
import org.jetbrains.skija.PaintStrokeJoin;
import org.jetbrains.skija.Path;
import org.jetbrains.skija.Rect;
import org.jetbrains.skija.Shader;
import org.jetbrains.skija.Surface;
import org.jetbrains.skija.Typeface;

public class SkijaGlowRenderer {
   private static final Minecraft mc = Minecraft.getInstance();
   private static final Map<String, Typeface> typefaceCache = new HashMap<>();
   private static final Map<String, Identifier> textureCache = new HashMap<>();
   private static final Set<Identifier> readyTextures = new HashSet<>();
   private static final Map<Identifier, int[]> textureSizes = new HashMap<>();
   private static volatile boolean skijaAvailable = detectSkijaAvailable();

   public static boolean isAvailable() {
      return skijaAvailable;
   }

   private static boolean detectSkijaAvailable() {
      if (!CpuFeatures.isAvx2Supported()) {
         System.err.println("[FlowerClient] Skija disabled: CPU does not support AVX2");
         return false;
      }

      try {
         Class.forName("org.jetbrains.skija.Path", true, SkijaGlowRenderer.class.getClassLoader());
         return true;
      } catch (Throwable t) {
         System.err.println("[FlowerClient] Skija disabled because native library loading failed: " + t);
         return false;
      }
   }

   public static void disable(Throwable t) {
      if (skijaAvailable) {
         skijaAvailable = false;
         System.err.println("[FlowerClient] Skija disabled after runtime failure: " + t);

         try {
            clearAllTextures();
         } catch (Throwable error) {
         }
      }
   }

   private static Typeface getTypeface(String fontName) {
      return typefaceCache.computeIfAbsent("system", key -> Typeface.makeDefault());
   }

   private static String getFontFileForCurrentMode() {
      return "system";
   }

   public static Identifier createGlowTexture(
      String text, float fontSize, Color textColor, Color glowColor, float glowRadius, boolean useGradient, Color gradientEndColor
   ) {
      return createGlowTexture(text, fontSize, textColor, glowColor, glowRadius, useGradient, gradientEndColor, null);
   }

   public static Identifier createGlowTexture(
      String text, float fontSize, Color textColor, Color glowColor, float glowRadius, boolean useGradient, Color gradientEndColor, String forceFontFile
   ) {
      if (!skijaAvailable) {
         return null;
      }

      double scale = mc.getWindow().getGuiScale();
      float scaledFontSize = (float)(fontSize * scale);
      float scaledGlowRadius = (float)(glowRadius * scale);
      String fontFile = forceFontFile != null ? forceFontFile : getFontFileForCurrentMode();
      String cacheKey = String.format(
         "%s_%s_%.1f_%08x_%08x_%.1f_%b_%s",
         text,
         fontFile,
         scaledFontSize,
         textColor.getRGB(),
         glowColor.getRGB(),
         scaledGlowRadius,
         useGradient,
         gradientEndColor != null ? Integer.toHexString(gradientEndColor.getRGB()) : "null"
      );
      if (textureCache.containsKey(cacheKey)) {
         return textureCache.get(cacheKey);
      }

      try {
         Typeface typeface = getTypeface(fontFile);
         Font font = new Font(typeface != null ? typeface : Typeface.makeDefault(), scaledFontSize);
         font.setEdging(FontEdging.SUBPIXEL_ANTI_ALIAS);
         font.setSubpixel(true);
         FontMetrics metrics = font.getMetrics();
         float textWidth = font.measureTextWidth(text);
         float textHeight = metrics.getDescent() - metrics.getAscent();
         float padding = Math.max(scaledGlowRadius * 3.0F, 15.0F);
         int width = (int)Math.ceil(textWidth + padding * 2.0F);
         int height = (int)Math.ceil(textHeight + padding * 2.0F);
         Surface surface = Surface.makeRasterN32Premul(width, height);

         Object resultId;
         surfaceScope: {
            Identifier id;
            try {
               Paint paint;
               paintScope: {
                  paint = new Paint();

                  try {
                     Canvas canvas = surface.getCanvas();
                     canvas.clear(0);
                     float x = padding;
                     float y = padding - metrics.getAscent();
                     paint.setAntiAlias(true);
                     if (scaledGlowRadius > 0.0F) {
                        ImageFilter blur = ImageFilter.makeBlur(scaledGlowRadius, scaledGlowRadius, FilterTileMode.CLAMP);

                        try {
                           paint.setImageFilter(blur);
                           paint.setColor(colorToSkija(glowColor));
                           canvas.drawString(text, x, y, font, paint);
                        } catch (Throwable error4) {
                           if (blur != null) {
                              try {
                                 blur.close();
                              } catch (Throwable error5) {
                                 error4.addSuppressed(error5);
                              }
                           }

                           throw error4;
                        }

                        if (blur != null) {
                           blur.close();
                        }
                     }

                     paint.setImageFilter(null);
                     if (useGradient && gradientEndColor != null) {
                        int[] colors = new int[]{colorToSkija(textColor), colorToSkija(gradientEndColor)};
                        paint.setShader(Shader.makeLinearGradient(x, y, x + textWidth, y, colors));
                     } else {
                        paint.setColor(colorToSkija(textColor));
                     }

                     canvas.drawString(text, x, y, font, paint);
                     Image image = surface.makeImageSnapshot();

                     NativeImage nativeImage;
                     try {
                        Data data = image.encodeToData(EncodedImageFormat.PNG);

                        try {
                           nativeImage = NativeImage.read(data.getBytes());
                        } catch (Throwable error8) {
                           if (data != null) {
                              try {
                                 data.close();
                              } catch (Throwable error) {
                                 error8.addSuppressed(error);
                              }
                           }

                           throw error8;
                        }

                        if (data != null) {
                           data.close();
                        }
                     } catch (Throwable error2) {
                        if (image != null) {
                           try {
                              image.close();
                           } catch (Throwable error9) {
                              error2.addSuppressed(error9);
                           }
                        }

                        throw error2;
                     }

                     if (image != null) {
                        image.close();
                     }

                     if (nativeImage != null) {
                        Identifier textureId = Identifier.fromNamespaceAndPath("flower", "glow_" + UUID.randomUUID().toString().substring(0, 8));
                        textureSizes.put(textureId, new int[]{width, height});
                        TextureUploads.registerLinear(textureId, nativeImage, () -> readyTextures.add(textureId));
                        textureCache.put(cacheKey, textureId);
                        font.close();
                        id = textureId;
                        break paintScope;
                     }

                     resultId = null;
                  } catch (Throwable error6) {
                     try {
                        paint.close();
                     } catch (Throwable error3) {
                        error6.addSuppressed(error3);
                     }

                     throw error6;
                  }

                  paint.close();
                  break surfaceScope;
               }

               paint.close();
            } catch (Throwable error10) {
               if (surface != null) {
                  try {
                     surface.close();
                  } catch (Throwable error7) {
                     error10.addSuppressed(error7);
                  }
               }

               throw error10;
            }

            if (surface != null) {
               surface.close();
            }

            return id;
         }

         if (surface != null) {
            surface.close();
         }

         return (Identifier)resultId;
      } catch (Throwable e) {
         disable(e);
         e.printStackTrace();
         return null;
      }
   }

   public static Identifier createCriticalDamageTexture(String text, Color glowColor) {
      return createCriticalDamageTexture(text, new Color(240, 231, 255, 255), glowColor);
   }

   public static Identifier createCriticalDamageTexture(String text, Color faceColor, Color glowColor) {
      if (skijaAvailable && text != null && !text.isEmpty()) {
         double guiScale = mc.getWindow().getGuiScale();
         float fontSize = (float)(15.0 * guiScale);
         float glowRadius = (float)(2.5 * guiScale);
         String cacheKey = String.format("critical_%s_%08x_%08x_%.2f", text, faceColor.getRGB(), glowColor.getRGB(), guiScale);
         if (textureCache.containsKey(cacheKey)) {
            return textureCache.get(cacheKey);
         }

         Typeface baseTypeface = null;
         Typeface weightedTypeface = null;

         Object resultId;
         try {
            Font font;
            fontScope: {
               baseTypeface = getTypeface("system");
               if (baseTypeface != null) {
                  try {
                     weightedTypeface = baseTypeface.makeClone(new FontVariation("wght", 850.0F));
                  } catch (Throwable ignored) {
                     weightedTypeface = null;
                  }
               }

               Typeface renderTypeface = weightedTypeface != null ? weightedTypeface : (baseTypeface != null ? baseTypeface : Typeface.makeDefault());
               font = new Font(renderTypeface, fontSize);

               Identifier id;
               try {
                  paintScope2: {
                     NativeImage nativeImage = null;
                     Paint paint = new Paint();

                     surfaceScope2: {
                        try {
                           Surface surface;
                           iconPathScope: {
                              font.setEdging(FontEdging.SUBPIXEL_ANTI_ALIAS);
                              font.setSubpixel(true);
                              FontMetrics metrics = font.getMetrics();
                              float textWidth = font.measureTextWidth(text);
                              float textHeight = metrics.getDescent() - metrics.getAscent();
                              float iconWidth = fontSize * 0.92F;
                              float iconHeight = fontSize * 0.82F;
                              float gap = fontSize * 0.14F;
                              float padding = Math.max(
                                 glowRadius * 3.2F, (float)(8.0 * guiScale)
                              );
                              int width = (int)Math.ceil(padding * 2.0F + iconWidth + gap + textWidth);
                              int height = (int)Math.ceil(padding * 2.0F + Math.max(textHeight, iconHeight));
                              surface = Surface.makeRasterN32Premul(width, height);

                              try {
                                 Path iconPath = new Path();

                                 drawScope: {
                                    try {
                                       Canvas canvas = surface.getCanvas();
                                       canvas.clear(0);
                                       float baseline = padding - metrics.getAscent();
                                       float iconX = padding;
                                       float iconY = baseline - iconHeight * 0.9F;
                                       float textX = padding + iconWidth + gap;
                                       iconPath.moveTo(
                                          iconX + iconWidth * 0.03F, iconY + iconHeight * 0.94F
                                       );
                                       iconPath.lineTo(
                                          iconX + iconWidth * 0.36F, iconY + iconHeight * 0.61F
                                       );
                                       iconPath.lineTo(
                                          iconX + iconWidth * 0.09F, iconY + iconHeight * 0.48F
                                       );
                                       iconPath.lineTo(
                                          iconX + iconWidth * 0.43F, iconY + iconHeight * 0.45F
                                       );
                                       iconPath.lineTo(
                                          iconX + iconWidth * 0.13F, iconY + iconHeight * 0.08F
                                       );
                                       iconPath.lineTo(
                                          iconX + iconWidth * 0.67F, iconY + iconHeight * 0.57F
                                       );
                                       iconPath.lineTo(iconX + iconWidth * 0.91F, iconY);
                                       iconPath.lineTo(
                                          iconX + iconWidth * 0.95F, iconY + iconHeight * 0.94F
                                       );
                                       iconPath.closePath();
                                       paint.setAntiAlias(true);
                                       paint.setStrokeJoin(PaintStrokeJoin.ROUND);
                                       paint.setStrokeCap(PaintStrokeCap.ROUND);
                                       ImageFilter blur = ImageFilter.makeBlur(glowRadius, glowRadius, FilterTileMode.CLAMP);

                                       try {
                                          paint.setMode(PaintMode.FILL);
                                          paint.setImageFilter(blur);
                                          paint.setShader(null);
                                          paint.setColor(
                                             colorToSkija(
                                                new Color(
                                                   glowColor.getRed(),
                                                   glowColor.getGreen(),
                                                   glowColor.getBlue(),
                                                   Math.min(110, Math.max(60, glowColor.getAlpha() / 2))
                                                )
                                             )
                                          );
                                          canvas.drawPath(iconPath, paint);
                                          canvas.drawString(text, textX, baseline, font, paint);
                                       } catch (Throwable error12) {
                                          if (blur != null) {
                                             try {
                                                blur.close();
                                             } catch (Throwable error4) {
                                                error12.addSuppressed(error4);
                                             }
                                          }

                                          throw error12;
                                       }

                                       if (blur != null) {
                                          blur.close();
                                       }

                                       int saved = canvas.save();
                                       canvas.translate(
                                          (float)(1.25 * guiScale),
                                          (float)(1.8 * guiScale)
                                       );
                                       paint.setImageFilter(null);
                                       paint.setShader(null);
                                       paint.setMode(PaintMode.STROKE);
                                       paint.setStrokeWidth((float)(2.15 * guiScale));
                                       paint.setColor(-870049995);
                                       canvas.drawPath(iconPath, paint);
                                       canvas.drawString(text, textX, baseline, font, paint);
                                       canvas.restoreToCount(saved);
                                       paint.setMode(PaintMode.STROKE);
                                       paint.setStrokeWidth((float)(1.25 * guiScale));
                                       paint.setColor(colorToSkija(new Color(75, 54, 98, 215)));
                                       canvas.drawPath(iconPath, paint);
                                       canvas.drawString(text, textX, baseline, font, paint);
                                       Color topFace = new Color(
                                          Math.min(
                                             255,
                                             (int)(
                                                faceColor.getRed() * 0.72
                                                   + 71.4
                                             )
                                          ),
                                          Math.min(
                                             255,
                                             (int)(
                                                faceColor.getGreen() * 0.72
                                                   + 71.4
                                             )
                                          ),
                                          Math.min(
                                             255,
                                             (int)(
                                                faceColor.getBlue() * 0.72
                                                   + 71.4
                                             )
                                          ),
                                          255
                                       );
                                       Color bottomFace = new Color(faceColor.getRed(), faceColor.getGreen(), faceColor.getBlue(), 255);
                                       paint.setMode(PaintMode.FILL);
                                       paint.setStrokeWidth(0.0F);
                                       Shader face = Shader.makeLinearGradient(
                                          0.0F,
                                          iconY,
                                          0.0F,
                                          baseline + metrics.getDescent(),
                                          new int[]{colorToSkija(topFace), colorToSkija(bottomFace)}
                                       );

                                       try {
                                          paint.setShader(face);
                                          canvas.drawPath(iconPath, paint);
                                          canvas.drawString(text, textX, baseline, font, paint);
                                       } catch (Throwable error10) {
                                          if (face != null) {
                                             try {
                                                face.close();
                                             } catch (Throwable error8) {
                                                error10.addSuppressed(error8);
                                             }
                                          }

                                          throw error10;
                                       }

                                       if (face != null) {
                                          face.close();
                                       }

                                       paint.setShader(null);
                                       Image image = surface.makeImageSnapshot();

                                       try {
                                          Data data = image.encodeToData(EncodedImageFormat.PNG);

                                          try {
                                             nativeImage = NativeImage.read(data.getBytes());
                                          } catch (Throwable error11) {
                                             if (data != null) {
                                                try {
                                                   data.close();
                                                } catch (Throwable error7) {
                                                   error11.addSuppressed(error7);
                                                }
                                             }

                                             throw error11;
                                          }

                                          if (data != null) {
                                             data.close();
                                          }
                                       } catch (Throwable error5) {
                                          if (image != null) {
                                             try {
                                                image.close();
                                             } catch (Throwable error6) {
                                                error5.addSuppressed(error6);
                                             }
                                          }

                                          throw error5;
                                       }

                                       if (image != null) {
                                          image.close();
                                       }

                                       if (nativeImage == null) {
                                          resultId = null;
                                          break drawScope;
                                       }

                                       Identifier textureId = Identifier.fromNamespaceAndPath(
                                          "flower", "critical_" + UUID.randomUUID().toString().substring(0, 8)
                                       );
                                       textureSizes.put(textureId, new int[]{width, height});
                                       TextureUploads.registerLinear(textureId, nativeImage, () -> readyTextures.add(textureId));
                                       textureCache.put(cacheKey, textureId);
                                       id = textureId;
                                    } catch (Throwable error14) {
                                       try {
                                          iconPath.close();
                                       } catch (Throwable error2) {
                                          error14.addSuppressed(error2);
                                       }

                                       throw error14;
                                    }

                                    iconPath.close();
                                    break iconPathScope;
                                 }

                                 iconPath.close();
                              } catch (Throwable error) {
                                 if (surface != null) {
                                    try {
                                       surface.close();
                                    } catch (Throwable error17) {
                                       error.addSuppressed(error17);
                                    }
                                 }

                                 throw error;
                              }

                              if (surface != null) {
                                 surface.close();
                              }
                              break surfaceScope2;
                           }

                           if (surface != null) {
                              surface.close();
                           }
                        } catch (Throwable error15) {
                           try {
                              paint.close();
                           } catch (Throwable error9) {
                              error15.addSuppressed(error9);
                           }

                           throw error15;
                        }

                        paint.close();
                        break paintScope2;
                     }

                     paint.close();
                     break fontScope;
                  }
               } catch (Throwable error16) {
                  try {
                     font.close();
                  } catch (Throwable error13) {
                     error16.addSuppressed(error13);
                  }

                  throw error16;
               }

               font.close();
               return id;
            }

            font.close();
         } catch (Throwable t) {
            disable(t);
            t.printStackTrace();
            return null;
         } finally {
            if (weightedTypeface != null) {
               try {
                  weightedTypeface.close();
               } catch (Throwable error3) {
               }
            }
         }

         return (Identifier)resultId;
      } else {
         return null;
      }
   }

   public static Identifier createArcTexture(
      float radius, float thickness, float startAngle, float sweepAngle, Color color, float glowRadius, int glowIntensity
   ) {
      if (!skijaAvailable) {
         return null;
      }

      double scale = mc.getWindow().getGuiScale();
      float scaledRadius = (float)(radius * scale);
      float scaledThickness = (float)(thickness * scale);
      float scaledGlow = (float)(glowRadius * scale);
      String cacheKey = String.format(
         "arc_%.1f_%.1f_%.1f_%.1f_%08x_%.1f_%d", scaledRadius, scaledThickness, startAngle, sweepAngle, color.getRGB(), scaledGlow, glowIntensity
      );
      if (textureCache.containsKey(cacheKey)) {
         return textureCache.get(cacheKey);
      }

      float padding = Math.max(scaledGlow * 2.0F, scaledThickness * 2.0F);
      int texSize = (int)Math.ceil((scaledRadius + padding) * 2.0F);

      try {
         Surface surface = Surface.makeRasterN32Premul(texSize, texSize);

         Object resultId;
         surfaceScope3: {
            Identifier id;
            try {
               Paint paint;
               paintScope3: {
                  paint = new Paint();

                  try {
                     Canvas canvas = surface.getCanvas();
                     canvas.clear(0);
                     paint.setAntiAlias(true);
                     paint.setMode(PaintMode.STROKE);
                     paint.setStrokeWidth(scaledThickness);
                     paint.setStrokeCap(PaintStrokeCap.ROUND);
                     float cx = texSize / 2.0F;
                     float cy = texSize / 2.0F;
                     Rect bounds = Rect.makeLTRB(cx - scaledRadius, cy - scaledRadius, cx + scaledRadius, cy + scaledRadius);
                     if (Math.abs(sweepAngle) > 0.1F) {
                        if (scaledGlow > 0.0F && glowIntensity > 0) {
                           ImageFilter blur = ImageFilter.makeBlur(scaledGlow, scaledGlow, FilterTileMode.CLAMP);

                           try {
                              paint.setImageFilter(blur);
                              paint.setColor(colorToSkija(color));

                              for (int i = 0; i < glowIntensity; i++) {
                                 canvas.drawArc(bounds.getLeft(), bounds.getTop(), bounds.getRight(), bounds.getBottom(), startAngle, sweepAngle, false, paint);
                              }
                           } catch (Throwable error5) {
                              if (blur != null) {
                                 try {
                                    blur.close();
                                 } catch (Throwable error2) {
                                    error5.addSuppressed(error2);
                                 }
                              }

                              throw error5;
                           }

                           if (blur != null) {
                              blur.close();
                           }
                        }

                        paint.setImageFilter(null);
                        paint.setColor(colorToSkija(color));
                        canvas.drawArc(bounds.getLeft(), bounds.getTop(), bounds.getRight(), bounds.getBottom(), startAngle, sweepAngle, false, paint);
                     }

                     Image image = surface.makeImageSnapshot();

                     NativeImage nativeImage;
                     try {
                        Data data = image.encodeToData(EncodedImageFormat.PNG);

                        try {
                           nativeImage = NativeImage.read(data.getBytes());
                        } catch (Throwable error) {
                           if (data != null) {
                              try {
                                 data.close();
                              } catch (Throwable error7) {
                                 error.addSuppressed(error7);
                              }
                           }

                           throw error;
                        }

                        if (data != null) {
                           data.close();
                        }
                     } catch (Throwable error6) {
                        if (image != null) {
                           try {
                              image.close();
                           } catch (Throwable error4) {
                              error6.addSuppressed(error4);
                           }
                        }

                        throw error6;
                     }

                     if (image != null) {
                        image.close();
                     }

                     if (nativeImage != null) {
                        Identifier textureId = Identifier.fromNamespaceAndPath("flower", "arc_" + UUID.randomUUID().toString().substring(0, 8));
                        textureSizes.put(textureId, new int[]{texSize, texSize});
                        TextureUploads.registerLinear(textureId, nativeImage, () -> readyTextures.add(textureId));
                        textureCache.put(cacheKey, textureId);
                        id = textureId;
                        break paintScope3;
                     }

                     resultId = null;
                  } catch (Throwable error10) {
                     try {
                        paint.close();
                     } catch (Throwable error8) {
                        error10.addSuppressed(error8);
                     }

                     throw error10;
                  }

                  paint.close();
                  break surfaceScope3;
               }

               paint.close();
            } catch (Throwable error3) {
               if (surface != null) {
                  try {
                     surface.close();
                  } catch (Throwable error9) {
                     error3.addSuppressed(error9);
                  }
               }

               throw error3;
            }

            if (surface != null) {
               surface.close();
            }

            return id;
         }

         if (surface != null) {
            surface.close();
         }

         return (Identifier)resultId;
      } catch (Throwable e) {
         disable(e);
         e.printStackTrace();
         return null;
      }
   }

   public static Identifier createGlowDiamondTexture(float size, Color innerColor, Color glowColor, float glowRadius) {
      if (!skijaAvailable) {
         return null;
      }

      double scale = mc.getWindow().getGuiScale();
      float scaledSize = (float)(size * scale);
      float scaledGlowRadius = (float)(glowRadius * scale);
      scaledSize = Math.max(2.0F, Math.min(128.0F, scaledSize));
      scaledGlowRadius = Math.max(0.0F, Math.min(48.0F, scaledGlowRadius));
      String cacheKey = String.format("diamond_%.2f_%08x_%08x_%.2f", scaledSize, innerColor.getRGB(), glowColor.getRGB(), scaledGlowRadius);
      if (textureCache.containsKey(cacheKey)) {
         return textureCache.get(cacheKey);
      }

      try {
         float padding = Math.max(scaledGlowRadius * 1.6F, 6.0F);
         int texSize = (int)Math.ceil(scaledSize * 2.0F + padding * 2.0F);
         texSize = Math.max(8, Math.min(texSize, 1024));
         Surface surface = Surface.makeRasterN32Premul(texSize, texSize);

         Object resultId;
         surfaceScope4: {
            Identifier id;
            try {
               Paint paint;
               paintScope4: {
                  paint = new Paint();

                  try {
                     Path glowPath = new Path();

                     glowPathScope: {
                        try {
                           Path innerPath;
                           innerPathScope: {
                              innerPath = new Path();

                              try {
                                 Canvas canvas = surface.getCanvas();
                                 canvas.clear(0);
                                 float cx = texSize / 2.0F;
                                 float cy = texSize / 2.0F;
                                 float outer = Math.min(scaledSize, texSize / 2.0F - 2.0F);
                                 float inner = outer * 0.72F;
                                 glowPath.moveTo(cx, cy - outer);
                                 glowPath.lineTo(cx + outer, cy);
                                 glowPath.lineTo(cx, cy + outer);
                                 glowPath.lineTo(cx - outer, cy);
                                 glowPath.closePath();
                                 innerPath.moveTo(cx, cy - inner);
                                 innerPath.lineTo(cx + inner, cy);
                                 innerPath.lineTo(cx, cy + inner);
                                 innerPath.lineTo(cx - inner, cy);
                                 innerPath.closePath();
                                 paint.setAntiAlias(true);
                                 if (scaledGlowRadius > 0.0F) {
                                    ImageFilter blur = ImageFilter.makeBlur(scaledGlowRadius, scaledGlowRadius, FilterTileMode.CLAMP);

                                    try {
                                       paint.setImageFilter(blur);
                                       paint.setShader(null);
                                       paint.setColor(colorToSkija(glowColor));
                                       canvas.drawPath(glowPath, paint);
                                    } catch (Throwable error4) {
                                       if (blur != null) {
                                          try {
                                             blur.close();
                                          } catch (Throwable error11) {
                                             error4.addSuppressed(error11);
                                          }
                                       }

                                       throw error4;
                                    }

                                    if (blur != null) {
                                       blur.close();
                                    }
                                 }

                                 paint.setImageFilter(null);
                                 paint.setShader(null);
                                 paint.setColor(colorToSkija(innerColor));
                                 canvas.drawPath(innerPath, paint);
                                 Image image = surface.makeImageSnapshot();

                                 NativeImage nativeImage;
                                 try {
                                    Data data = image.encodeToData(EncodedImageFormat.PNG);

                                    try {
                                       nativeImage = NativeImage.read(data.getBytes());
                                    } catch (Throwable error8) {
                                       if (data != null) {
                                          try {
                                             data.close();
                                          } catch (Throwable error5) {
                                             error8.addSuppressed(error5);
                                          }
                                       }

                                       throw error8;
                                    }

                                    if (data != null) {
                                       data.close();
                                    }
                                 } catch (Throwable error) {
                                    if (image != null) {
                                       try {
                                          image.close();
                                       } catch (Throwable error2) {
                                          error.addSuppressed(error2);
                                       }
                                    }

                                    throw error;
                                 }

                                 if (image != null) {
                                    image.close();
                                 }

                                 if (nativeImage != null) {
                                    Identifier textureId = Identifier.fromNamespaceAndPath(
                                       "flower", "glow_diamond_" + UUID.randomUUID().toString().substring(0, 8)
                                    );
                                    textureSizes.put(textureId, new int[]{texSize, texSize});
                                    TextureUploads.registerLinear(textureId, nativeImage, () -> readyTextures.add(textureId));
                                    textureCache.put(cacheKey, textureId);
                                    id = textureId;
                                    break innerPathScope;
                                 }

                                 resultId = null;
                              } catch (Throwable error3) {
                                 try {
                                    innerPath.close();
                                 } catch (Throwable error6) {
                                    error3.addSuppressed(error6);
                                 }

                                 throw error3;
                              }

                              innerPath.close();
                              break glowPathScope;
                           }

                           innerPath.close();
                        } catch (Throwable error10) {
                           try {
                              glowPath.close();
                           } catch (Throwable error9) {
                              error10.addSuppressed(error9);
                           }

                           throw error10;
                        }

                        glowPath.close();
                        break paintScope4;
                     }

                     glowPath.close();
                  } catch (Throwable error7) {
                     try {
                        paint.close();
                     } catch (Throwable error12) {
                        error7.addSuppressed(error12);
                     }

                     throw error7;
                  }

                  paint.close();
                  break surfaceScope4;
               }

               paint.close();
            } catch (Throwable error13) {
               if (surface != null) {
                  try {
                     surface.close();
                  } catch (Throwable error14) {
                     error13.addSuppressed(error14);
                  }
               }

               throw error13;
            }

            if (surface != null) {
               surface.close();
            }

            return id;
         }

         if (surface != null) {
            surface.close();
         }

         return (Identifier)resultId;
      } catch (Throwable t) {
         disable(t);
         t.printStackTrace();
         return null;
      }
   }

   public static boolean isTextureReady(Identifier id) {
      return id != null && readyTextures.contains(id);
   }

   public static int[] getTextureSize(Identifier id) {
      return textureSizes.get(id);
   }

   public static void renderSimpleGlow(
      PoseStack matrices, String text, float x, float y, Color color, float scale, float glowRadius, int layers, boolean shadow
   ) {
      FontRenderer font = FontManager.ui;
      if (font != null) {
         for (int i = layers; i > 0; i--) {
            float offset = i * 0.5F * scale;
            int alpha = color.getAlpha() / (i + 1);
            Color glowColor = new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.min(255, alpha));
            font.drawString(
               matrices,
               text,
               x - offset,
               y - offset,
               glowColor.getRed() / 255.0F,
               glowColor.getGreen() / 255.0F,
               glowColor.getBlue() / 255.0F,
               glowColor.getAlpha() / 255.0F,
               shadow
            );
            font.drawString(
               matrices,
               text,
               x + offset,
               y - offset,
               glowColor.getRed() / 255.0F,
               glowColor.getGreen() / 255.0F,
               glowColor.getBlue() / 255.0F,
               glowColor.getAlpha() / 255.0F,
               shadow
            );
            font.drawString(
               matrices,
               text,
               x - offset,
               y + offset,
               glowColor.getRed() / 255.0F,
               glowColor.getGreen() / 255.0F,
               glowColor.getBlue() / 255.0F,
               glowColor.getAlpha() / 255.0F,
               shadow
            );
            font.drawString(
               matrices,
               text,
               x + offset,
               y + offset,
               glowColor.getRed() / 255.0F,
               glowColor.getGreen() / 255.0F,
               glowColor.getBlue() / 255.0F,
               glowColor.getAlpha() / 255.0F,
               shadow
            );
         }

         font.drawString(
            matrices,
            text,
            x,
            y,
            color.getRed() / 255.0F,
            color.getGreen() / 255.0F,
            color.getBlue() / 255.0F,
            color.getAlpha() / 255.0F,
            shadow
         );
      }
   }

   private static int colorToSkija(Color c) {
      return c.getAlpha() << 24 | c.getRed() << 16 | c.getGreen() << 8 | c.getBlue();
   }

   public static void cleanupTexture(Identifier id) {
      if (id != null) {
         readyTextures.remove(id);
         textureSizes.remove(id);
         mc.execute(() -> {
            if (mc.getTextureManager() != null) {
               mc.getTextureManager().release(id);
            }
         });
         textureCache.entrySet().removeIf(e -> e.getValue().equals(id));
      }
   }

   public static void clearAllTextures() {
      for (Identifier id : textureCache.values()) {
         readyTextures.remove(id);
         textureSizes.remove(id);
         mc.execute(() -> {
            if (mc.getTextureManager() != null) {
               mc.getTextureManager().release(id);
            }
         });
      }

      textureCache.clear();
      readyTextures.clear();
      textureSizes.clear();
   }
}
