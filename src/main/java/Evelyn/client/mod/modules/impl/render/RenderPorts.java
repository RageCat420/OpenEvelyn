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

   static double number(Module module, String text, double var2) {
      return find(module, text) instanceof SliderSetting sliderSetting ? sliderSetting.getValue() : var2;
   }

   static int argb(Color color, double var1) {
      int var3 = (int)Math.max(0L, Math.min(255L, Math.round(color.getAlpha() * var1)));
      return var3 << 24 | color.getRGB() & 16777215;
   }

   public static void installHoles(Module module) {
      holes = module;
      holeStyle = module.add(new EnumSetting<>("Style", RenderPorts.HoleStyle.Classic));
      holeGlowHeight = module.add(new SliderSetting("GlowHeight", 1.0, 0.1, 3.0, 0.05, () -> holeStyle.getValue() == RenderPorts.HoleStyle.Glow));
      holeLineWidth = module.add(new SliderSetting("GlowLineWidth", 1.5, 0.5, 5.0, 0.1, () -> holeStyle.getValue() == RenderPorts.HoleStyle.Glow));
   }

   public static boolean drawHoles(PoseStack poseStack, List<BlockPos> list, ColorSetting colorSetting3, ColorSetting colorSetting2, ColorSetting colorSetting, double var5) {
      Minecraft client = Minecraft.getInstance();
      if (holeStyle == null || holeStyle.getValue() != RenderPorts.HoleStyle.Glow || client.player == null) {
         return false;
      }

      if (!list.isEmpty() && (colorSetting3.booleanValue || colorSetting.booleanValue)) {
         Vec3 vec = client.gameRenderer.getMainCamera().position();
         Vec3 vec2 = client.player.position();
         double var10 = number(holes, "StartFade", 5.0);
         double var12 = number(holes, "Distance", 6.0);
         float var14 = holeGlowHeight.getValueFloat();
         if (colorSetting3.booleanValue) {
            BufferBuilder bufferBuilder2 = Tesselator.getInstance().begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);

            for (BlockPos pos : list) {
               int var18 = argb(colorSetting3.getValue(), distanceFade(vec2, pos, var10, var12));
               if (var18 >>> 24 != 0) {
                  int var19 = var18 & 16777215;
                  float var20 = (float)(pos.getX() - vec.x);
                  float var21 = (float)(pos.getY() - vec.y) + 0.003F;
                  float var22 = (float)(pos.getZ() - vec.z);
                  float var23 = var20 + 1.0F;
                  float var24 = var22 + 1.0F;
                  float var25 = var21 + var14;
                  quad(bufferBuilder2, poseStack, var20, var21, var22, var20, var21, var24, var23, var21, var24, var23, var21, var22, var18, var18);
                  quad(bufferBuilder2, poseStack, var20, var21, var22, var23, var21, var22, var23, var25, var22, var20, var25, var22, var18, var19);
                  quad(bufferBuilder2, poseStack, var23, var21, var24, var20, var21, var24, var20, var25, var24, var23, var25, var24, var18, var19);
                  quad(bufferBuilder2, poseStack, var20, var21, var24, var20, var21, var22, var20, var25, var22, var20, var25, var24, var18, var19);
                  quad(bufferBuilder2, poseStack, var23, var21, var22, var23, var21, var24, var23, var25, var24, var23, var25, var22, var18, var19);
               }
            }

            WorldDrawing.draw(bufferBuilder2.build(), false);
         }

         if (colorSetting.booleanValue) {
            BufferBuilder bufferBuilder = Tesselator.getInstance().begin(Mode.LINES, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH);
            float var32 = holeLineWidth.getValueFloat();

            for (BlockPos pos2 : list) {
               int var35 = argb(colorSetting.getValue(), distanceFade(vec2, pos2, var10, var12));
               if (var35 >>> 24 != 0) {
                  double var36 = pos2.getX() - vec.x;
                  double var37 = pos2.getY() - vec.y + 0.003;
                  double var38 = pos2.getZ() - vec.z;
                  double var26 = var36 + 1.0;
                  double var28 = var38 + 1.0;
                  WorldGeometry.line(poseStack, bufferBuilder, var36, var37, var38, var26, var37, var38, var35, var32);
                  WorldGeometry.line(poseStack, bufferBuilder, var26, var37, var38, var26, var37, var28, var35, var32);
                  WorldGeometry.line(poseStack, bufferBuilder, var26, var37, var28, var36, var37, var28, var35, var32);
                  WorldGeometry.line(poseStack, bufferBuilder, var36, var37, var28, var36, var37, var38, var35, var32);

                  for (int index = 0; index < 4; index++) {
                     fadingEdge(
                        bufferBuilder, poseStack, (float)((index & 1) == 0 ? var36 : var26), (float)var37, (float)((index & 2) == 0 ? var38 : var28), var14, var35, var32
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

   private static double distanceFade(Vec3 vec, BlockPos pos, double var2, double var4) {
      double var6 = vec.distanceTo(pos.getCenter());
      return !(var6 <= var2) && !(var4 <= var2) ? Math.max(0.0, 1.0 - (var6 - var2) / (var4 - var2)) : 1.0;
   }

   private static void quad(
      VertexConsumer vertexConsumer,
      PoseStack poseStack,
      float var2,
      float var3,
      float var4,
      float var5,
      float var6,
      float var7,
      float var8,
      float var9,
      float var10,
      float var11,
      float var12,
      float var13,
      int var14,
      int var15
   ) {
      vertexConsumer.addVertex(poseStack.last().pose(), var2, var3, var4).setColor(var14);
      vertexConsumer.addVertex(poseStack.last().pose(), var5, var6, var7).setColor(var14);
      vertexConsumer.addVertex(poseStack.last().pose(), var8, var9, var10).setColor(var15);
      vertexConsumer.addVertex(poseStack.last().pose(), var11, var12, var13).setColor(var15);
   }

   private static void fadingEdge(VertexConsumer vertexConsumer, PoseStack poseStack, float var2, float var3, float var4, float var5, int var6, float var7) {
      vertexConsumer.addVertex(poseStack.last().pose(), var2, var3, var4).setColor(var6).setNormal(poseStack.last(), 0.0F, 1.0F, 0.0F).setLineWidth(var7);
      vertexConsumer.addVertex(poseStack.last().pose(), var2, var3 + var5, var4).setColor(var6 & 16777215).setNormal(poseStack.last(), 0.0F, 1.0F, 0.0F).setLineWidth(var7);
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
         long var26 = System.nanoTime();
         double var8 = Math.min(0.1, (var26 - lastHighlight) / 1.0E9);
         boolean var10 = var26 - lastHighlight > 500000000L;
         lastHighlight = var26;
         long var11 = System.currentTimeMillis();
         if (var10) {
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
               double var19 = Math.abs(array[0] - current[0]) + Math.abs(array[1] - current[1]) + Math.abs(array[2] - current[2]);
               double var21 = slide.getValue() && hasCurrent && !(var19 > 12.0) ? 1.0 - Math.exp(-var8 * slideSpeed.getValue()) : 1.0;

               for (int index = 0; index < 6; index++) {
                  current[index] = current[index] + (array[index] - current[index]) * var21;
               }

               hasCurrent = true;
               TRAILS.remove(pos);
               TRAILS.put(pos, new RenderPorts.Trail(new AABB(current[0], current[1], current[2], current[3], current[4], current[5]), var11));
            }
         }

         if (pos == null) {
            hasCurrent = false;
         }

         double var27 = trail.getValue() ? trailTime.getValue() : 0.0;
         Iterator iterator2 = TRAILS.entrySet().iterator();

         while (iterator2.hasNext()) {
            Entry entry = (Entry)iterator2.next();
            if (!((BlockPos)entry.getKey()).equals(pos) && var11 - ((RenderPorts.Trail)entry.getValue()).time() >= var27) {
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
                  argb(colorSetting2.getValue(), trailAlpha(entry2, pos, var11, var27))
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
                  argb(colorSetting.getValue(), trailAlpha(entry3, pos, var11, var27)),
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

   private static double trailAlpha(Entry<BlockPos, RenderPorts.Trail> entry, BlockPos pos, long var2, double var4) {
      if (((BlockPos)entry.getKey()).equals(pos)) {
         return 1.0;
      }

      double var6 = 1.0 - (var2 - ((RenderPorts.Trail)entry.getValue()).time()) / Math.max(1.0, var4);
      return Math.max(0.0, var6 * var6);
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
         long var1 = System.nanoTime();
         patternTime = patternTime + Math.max(0.0, Math.min(0.1, (var1 - lastPattern) / 1.0E9)) * patternSpeed.getValue();
         lastPattern = var1;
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
