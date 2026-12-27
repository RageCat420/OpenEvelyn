package Evelyn.client.mod.modules.impl.render;

import Evelyn.client.api.utils.render.NativePostEffect;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldGeometry;
import Evelyn.client.mod.modules.Module;
import Evelyn.client.mod.modules.settings.Setting;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.ColorSetting;
import Evelyn.client.mod.modules.settings.impl.EnumSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.awt.Color;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class RenderPorts {
   private static Module holes;
   private static EnumSetting<RenderPorts.HoleStyle> holeStyle;
   private static SliderSetting holeGlowHeight;
   private static SliderSetting holeLineWidth;
   private static BooleanSetting slide;
   private static SliderSetting slideSpeed;
   private static BooleanSetting trail;
   private static SliderSetting trailTime;
   private static SliderSetting highlightWidth;
   private static final Map<BlockPos, RenderPorts.Trail> TRAILS = new LinkedHashMap<>();
   private static final double[] current = new double[6];
   private static boolean hasCurrent;
   private static long lastHighlight;
   private static EnumSetting<RenderPorts.OutlineStyle> outlineStyle;
   private static ColorSetting color2;
   private static ColorSetting color3;
   private static SliderSetting patternSpeed;
   private static SliderSetting patternScale;
   private static long lastPattern;
   private static double patternTime;

   private RenderPorts() {
   }

   static Setting find(Module module, String text) {
      for (Setting setting : module.getSettings()) {
         if (text.equals(setting.getName())) {
            return setting;
         }
      }

      return null;
   }

   static double number(Module module, String text, double defaultValue) {
      return find(module, text) instanceof SliderSetting sliderSetting ? sliderSetting.getValue() : defaultValue;
   }

   static int argb(Color color, double alpha) {
      int alphaChannel = (int)Math.max(0L, Math.min(255L, Math.round(color.getAlpha() * alpha)));
      return alphaChannel << 24 | color.getRGB() & 16777215;
   }

   public static void installHoles(Module module) {
      holes = module;
      holeStyle = module.add(new EnumSetting<>("Style", RenderPorts.HoleStyle.Classic));
      holeGlowHeight = module.add(new SliderSetting("GlowHeight", 1.0, 0.1, 3.0, 0.05, () -> holeStyle.getValue() == RenderPorts.HoleStyle.Glow));
      holeLineWidth = module.add(new SliderSetting("GlowLineWidth", 1.5, 0.5, 5.0, 0.1, () -> holeStyle.getValue() == RenderPorts.HoleStyle.Glow));
   }

   public static boolean drawHoles(PoseStack poseStack, List<BlockPos> list, ColorSetting colorSetting3, ColorSetting colorSetting2, ColorSetting colorSetting, double height) {
      Minecraft client = Minecraft.getInstance();
      if (holeStyle == null || holeStyle.getValue() != RenderPorts.HoleStyle.Glow || client.player == null) {
         return false;
      }

      if (!list.isEmpty() && (colorSetting3.booleanValue || colorSetting.booleanValue)) {
         Vec3 vec = client.gameRenderer.getMainCamera().position();
         Vec3 vec2 = client.player.position();
         double number2 = number(holes, "StartFade", 5.0);
         double number3 = number(holes, "Distance", 6.0);
         float holeGlowHeight2 = holeGlowHeight.getValueFloat();
         if (colorSetting3.booleanValue) {
            BufferBuilder bufferBuilder2 = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            for (BlockPos pos : list) {
               int colorSetting32 = argb(colorSetting3.getValue(), distanceFade(vec2, pos, number2, number3));
               if (colorSetting32 >>> 24 != 0) {
                  int transparentColor = colorSetting32 & 16777215;
                  float x2 = (float)(pos.getX() - vec.x);
                  float y2 = (float)(pos.getY() - vec.y) + 0.003F;
                  float z2 = (float)(pos.getZ() - vec.z);
                  float maxX = x2 + 1.0F;
                  float maxZ = z2 + 1.0F;
                  float topY = y2 + holeGlowHeight2;
                  quad(bufferBuilder2, poseStack, x2, y2, z2, x2, y2, maxZ, maxX, y2, maxZ, maxX, y2, z2, colorSetting32, colorSetting32);
                  quad(bufferBuilder2, poseStack, x2, y2, z2, maxX, y2, z2, maxX, topY, z2, x2, topY, z2, colorSetting32, transparentColor);
                  quad(bufferBuilder2, poseStack, maxX, y2, maxZ, x2, y2, maxZ, x2, topY, maxZ, maxX, topY, maxZ, colorSetting32, transparentColor);
                  quad(bufferBuilder2, poseStack, x2, y2, maxZ, x2, y2, z2, x2, topY, z2, x2, topY, maxZ, colorSetting32, transparentColor);
                  quad(bufferBuilder2, poseStack, maxX, y2, z2, maxX, y2, maxZ, maxX, topY, maxZ, maxX, topY, z2, colorSetting32, transparentColor);
               }
            }

            WorldDrawing.draw(bufferBuilder2.build(), false);
         }

         if (colorSetting.booleanValue) {
            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            float holeLineWidth2 = holeLineWidth.getValueFloat();

            for (BlockPos pos2 : list) {
               int colorSetting4 = argb(colorSetting.getValue(), distanceFade(vec2, pos2, number2, number3));
               if (colorSetting4 >>> 24 != 0) {
                  double x3 = pos2.getX() - vec.x;
                  double y3 = pos2.getY() - vec.y + 0.003;
                  double z3 = pos2.getZ() - vec.z;
                  double maxXD = x3 + 1.0;
                  double maxZD = z3 + 1.0;
                  WorldGeometry.line(poseStack, bufferBuilder, x3, y3, z3, maxXD, y3, z3, colorSetting4, holeLineWidth2);
                  WorldGeometry.line(poseStack, bufferBuilder, maxXD, y3, z3, maxXD, y3, maxZD, colorSetting4, holeLineWidth2);
                  WorldGeometry.line(poseStack, bufferBuilder, maxXD, y3, maxZD, x3, y3, maxZD, colorSetting4, holeLineWidth2);
                  WorldGeometry.line(poseStack, bufferBuilder, x3, y3, maxZD, x3, y3, z3, colorSetting4, holeLineWidth2);

                  for (int index = 0; index < 4; index++) {
                     fadingEdge(
                        bufferBuilder, poseStack, (float)((index & 1) == 0 ? x3 : maxXD), (float)y3, (float)((index & 2) == 0 ? z3 : maxZD), holeGlowHeight2, colorSetting4, holeLineWidth2
                     );
                  }
               }
            }

            WorldDrawing.draw(bufferBuilder.build(), false);
         }

         return true;
      } else {
         return true;
      }
   }

   private static double distanceFade(Vec3 vec, BlockPos pos, double startFade, double endDistance) {
      double distance = vec.distanceTo(pos.getCenter());
      return !(distance <= startFade) && !(endDistance <= startFade) ? Math.max(0.0, 1.0 - (distance - startFade) / (endDistance - startFade)) : 1.0;
   }

   private static void quad(
      VertexConsumer vertexConsumer,
      PoseStack poseStack,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int color1,
      int color2
   ) {
      vertexConsumer.addVertex(poseStack.last().pose(), x1, y1, z1).setColor(color1);
      vertexConsumer.addVertex(poseStack.last().pose(), x2, y2, z2).setColor(color1);
      vertexConsumer.addVertex(poseStack.last().pose(), x3, y3, z3).setColor(color2);
      vertexConsumer.addVertex(poseStack.last().pose(), x4, y4, z4).setColor(color2);
   }

   private static void fadingEdge(VertexConsumer vertexConsumer, PoseStack poseStack, float x, float y, float z, float height, int color, float lineWidth) {
      vertexConsumer.addVertex(poseStack.last().pose(), x, y, z).setColor(color).setNormal(poseStack.last(), 0.0F, 1.0F, 0.0F).setLineWidth(lineWidth);
      vertexConsumer.addVertex(poseStack.last().pose(), x, y + height, z).setColor(color & 16777215).setNormal(poseStack.last(), 0.0F, 1.0F, 0.0F).setLineWidth(lineWidth);
   }

   public static void installHighlight(Module module) {
      slide = module.add(new BooleanSetting("Slide", true));
      slideSpeed = module.add(new SliderSetting("SlideSpeed", 18.0, 1.0, 40.0, 0.5, () -> slide.getValue()));
      trail = module.add(new BooleanSetting("Trail", true));
      trailTime = module.add(new SliderSetting("TrailTime", 350.0, 50.0, 1500.0, 10.0, () -> trail.getValue()).setSuffix("ms"));
      highlightWidth = module.add(new SliderSetting("LineWidth", 1.5, 0.5, 5.0, 0.1));
   }

   public static boolean drawHighlight(Module module, PoseStack poseStack) {
      Minecraft client = Minecraft.getInstance();
      if (slide != null
         && (slide.getValue() || trail.getValue())
         && client.level != null
         && find(module, "Fill") instanceof ColorSetting colorSetting2
         && find(module, "Box") instanceof ColorSetting colorSetting
         && find(module, "Depth") instanceof BooleanSetting booleanSetting) {
         long now = System.nanoTime();
         double deltaSeconds = Math.min(0.1, (now - lastHighlight) / 1.0E9);
         boolean resetTrails = now - lastHighlight > 500000000L;
         lastHighlight = now;
         long now2 = System.currentTimeMillis();
         if (resetTrails) {
            TRAILS.clear();
            hasCurrent = false;
         }

         BlockPos pos = null;
         if (client.hitResult instanceof BlockHitResult blockHitResult && blockHitResult.getType() == Type.BLOCK) {
            BlockState state2 = client.level.getBlockState(blockHitResult.getBlockPos());
            VoxelShape voxelShape = state2.getShape(client.level, blockHitResult.getBlockPos());
            if (!voxelShape.isEmpty()) {
               pos = blockHitResult.getBlockPos().immutable();
               AABB box2 = voxelShape.bounds().move(pos);
               double[] array = new double[]{box2.minX, box2.minY, box2.minZ, box2.maxX, box2.maxY, box2.maxZ};
               double boxShift = Math.abs(array[0] - current[0]) + Math.abs(array[1] - current[1]) + Math.abs(array[2] - current[2]);
               double slide2 = slide.getValue() && hasCurrent && !(boxShift > 12.0) ? 1.0 - Math.exp(-deltaSeconds * slideSpeed.getValue()) : 1.0;

               for (int index = 0; index < 6; index++) {
                  current[index] = current[index] + (array[index] - current[index]) * slide2;
               }

               hasCurrent = true;
               TRAILS.remove(pos);
               TRAILS.put(pos, new RenderPorts.Trail(new AABB(current[0], current[1], current[2], current[3], current[4], current[5]), now2));
            }
         }

         if (pos == null) {
            hasCurrent = false;
         }

         double trail2 = trail.getValue() ? trailTime.getValue() : 0.0;
         Iterator iterator2 = TRAILS.entrySet().iterator();

         while (iterator2.hasNext()) {
            Entry entry = (Entry)iterator2.next();
            if (!((BlockPos)entry.getKey()).equals(pos) && now2 - ((RenderPorts.Trail)entry.getValue()).time() >= trail2) {
               iterator2.remove();
            }
         }

         if (TRAILS.isEmpty()) {
            return true;
         }

         Vec3 vec = client.gameRenderer.getMainCamera().position().reverse();
         if (colorSetting2.booleanValue) {
            BufferBuilder bufferBuilder2 = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            for (Entry entry2 : TRAILS.entrySet()) {
               WorldGeometry.box(
                  poseStack,
                  bufferBuilder2,
                  ((RenderPorts.Trail)entry2.getValue()).box().inflate(0.002).move(vec),
                  argb(colorSetting2.getValue(), trailAlpha(entry2, pos, now2, trail2))
               );
            }

            WorldDrawing.draw(bufferBuilder2.build(), booleanSetting.getValue());
         }

         if (colorSetting.booleanValue) {
            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);

            for (Entry entry3 : TRAILS.entrySet()) {
               WorldGeometry.outline(
                  poseStack,
                  bufferBuilder,
                  ((RenderPorts.Trail)entry3.getValue()).box().inflate(0.002).move(vec),
                  argb(colorSetting.getValue(), trailAlpha(entry3, pos, now2, trail2)),
                  highlightWidth.getValueFloat()
               );
            }

            WorldDrawing.draw(bufferBuilder.build(), false);
         }

         return true;
      } else {
         return false;
      }
   }

   private static double trailAlpha(Entry<BlockPos, RenderPorts.Trail> entry, BlockPos pos, long nowMillis, double trailDuration) {
      if (((BlockPos)entry.getKey()).equals(pos)) {
         return 1.0;
      }

      double entry2 = 1.0 - (nowMillis - ((RenderPorts.Trail)entry.getValue()).time()) / Math.max(1.0, trailDuration);
      return Math.max(0.0, entry2 * entry2);
   }

   public static void installShader(Module module) {
      outlineStyle = module.add(new EnumSetting<>("OutlineStyle", RenderPorts.OutlineStyle.Overlay, () -> pattern(module)));
      color2 = module.add(new ColorSetting("PatternColor2", new Color(255, 115, 190), () -> pattern(module)));
      color3 = module.add(new ColorSetting("PatternColor3", new Color(90, 215, 255), () -> pattern(module)));
      patternSpeed = module.add(new SliderSetting("PatternSpeed", 1.0, 0.0, 5.0, 0.05, () -> pattern(module)));
      patternScale = module.add(new SliderSetting("PatternScale", 1.0, 0.2, 5.0, 0.05, () -> pattern(module)));
   }

   private static boolean pattern(Module module) {
      return find(module, "Mode") instanceof EnumSetting enumSetting
         && enumSetting.getValue().ordinal() >= 4
         && find(module, "Page") instanceof EnumSetting enumSetting2
         && enumSetting2.getValue().name().equals("Color");
   }

   public static void shaderUniforms(NativePostEffect nativePostEffect) {
      if (nativePostEffect != null && patternSpeed != null) {
         long now = System.nanoTime();
         patternTime = patternTime + Math.max(0.0, Math.min(0.1, (now - lastPattern) / 1.0E9)) * patternSpeed.getValue();
         lastPattern = now;
         RenderTarget renderTarget = Minecraft.getInstance().getMainRenderTarget();
         nativePostEffect.setUniformValue("u_Resolution", Math.max(1, renderTarget.width), Math.max(1, renderTarget.height));
         nativePostEffect.setUniformValue("u_StyleTime", (float)patternTime);
         nativePostEffect.setUniformValue("u_StyleScale", patternScale.getValueFloat());
         nativePostEffect.setUniformValue("u_Color2", color2.getValue().getRed() / 255.0F, color2.getValue().getGreen() / 255.0F, color2.getValue().getBlue() / 255.0F);
         nativePostEffect.setUniformValue("u_Color3", color3.getValue().getRed() / 255.0F, color3.getValue().getGreen() / 255.0F, color3.getValue().getBlue() / 255.0F);
         nativePostEffect.setUniformValue("u_OutlineStyle", outlineStyle.getValue().ordinal());
      }
   }

   public enum HoleStyle {
      Classic,
      Glow;
   }

   public enum OutlineStyle {
      Solid,
      Glow,
      Overlay,
      Multi;
   }

   private record Trail(AABB box, long time) {
   }
}
