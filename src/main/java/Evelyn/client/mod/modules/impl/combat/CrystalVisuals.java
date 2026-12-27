package Evelyn.client.mod.modules.impl.combat;

import Evelyn.client.api.events.impl.Render3DEvent;
import Evelyn.client.api.utils.render.Render3DUtil;
import Evelyn.client.api.utils.render.WorldDrawing;
import Evelyn.client.api.utils.render.WorldTextRenderer;
import Evelyn.client.mod.modules.settings.impl.BooleanSetting;
import Evelyn.client.mod.modules.settings.impl.SliderSetting;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.Color;
import java.text.DecimalFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class CrystalVisuals {
   public static BooleanSetting slide;
   public static SliderSetting slideSpeed;
   private static final DecimalFormat DECIMAL = new DecimalFormat("0.00");
   private static double minX;
   private static double minY;
   private static double minZ;
   private static boolean has;
   private static long lastNanos;
   private static long drawnFrame = -1L;

   private CrystalVisuals() {
   }

   public static void install(CrystalBot crystalBot) {
      slide = crystalBot.add(new BooleanSetting("Slide", true, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.RENDER, crystalBot.render)));
      slideSpeed = crystalBot.add(new SliderSetting("SlideSpeed", 12.0, 1.0, 40.0, 0.5, new CrystalExtras.Visible(crystalBot.page, CrystalBot.Page.RENDER, slide)));
   }

   public static void drawPlace(CrystalBot crystalBot, Render3DEvent event, BlockPos pos2, double var3, float var5) {
      if (slide != null && slide.getValue()) {
         long var6 = WorldDrawing.frame();
         BlockPos pos = crystalBot.getPlacePos();
         if (pos != null && pos.equals(pos2)) {
            if (drawnFrame != var6) {
               drawnFrame = var6;
               draw(crystalBot, event, step(pos2), var3, var5);
            }
         } else if (pos != null) {
            if (var5 >= 0.999F) {
               draw(crystalBot, event, new AABB(pos2), var3, var5);
            }
         } else {
            if (has && drawnFrame != var6) {
               drawnFrame = var6;
               lastNanos = System.nanoTime();
               draw(crystalBot, event, new AABB(minX, minY, minZ, minX + 1.0, minY + 1.0, minZ + 1.0), var3, var5);
            }
         }
      } else {
         draw(crystalBot, event, new AABB(pos2), var3, var5);
      }
   }

   private static AABB step(BlockPos pos) {
      long var1 = System.nanoTime();
      double var3 = lastNanos == 0L ? 0.0 : Math.min(0.1, (var1 - lastNanos) / 1.0E9);
      lastNanos = var1;
      double var5 = pos.getX();
      double var7 = pos.getY();
      double var9 = pos.getZ();
      double var11 = var5 - minX;
      double var13 = var7 - minY;
      double var15 = var9 - minZ;
      if (has && !(var11 * var11 + var13 * var13 + var15 * var15 > 64.0)) {
         double var17 = 1.0 - Math.exp(-var3 * slideSpeed.getValue());
         minX += var11 * var17;
         minY += var13 * var17;
         minZ += var15 * var17;
      } else {
         minX = var5;
         minY = var7;
         minZ = var9;
         has = true;
      }

      return new AABB(minX, minY, minZ, minX + 1.0, minY + 1.0, minZ + 1.0);
   }

   private static void draw(CrystalBot crystalBot, Render3DEvent event, AABB box2, double var3, float var5) {
      Render3DUtil.drawFill(event.matrixStack, box2, withAlpha(crystalBot.fill.getValue(), var5));
      Render3DUtil.drawBox(event.matrixStack, box2, withAlpha(crystalBot.box.getValue(), var5), 1.0F);
      if (crystalBot.text.getValue() && var3 > 0.0) {
         Color color = crystalBot.textColor.getValue();
         int var7 = Math.max(0, Math.min(255, Math.round(color.getAlpha() * var5)));
         Vec3 vec = box2.getCenter();
         text(vec, DECIMAL.format(var3), var7 << 24 | color.getRGB() & 16777215, crystalBot.textScale.getValueFloat());
      }
   }

   private static Color withAlpha(Color color, float var1) {
      return new Color(color.getRed(), color.getGreen(), color.getBlue(), Math.max(0, Math.min(255, Math.round(color.getAlpha() * var1))));
   }

   private static void text(Vec3 vec, String text2, int var2, float var3) {
      Minecraft client = Minecraft.getInstance();
      PoseStack poseStack = new PoseStack();
      Vec3 vec2 = client.gameRenderer.getMainCamera().position();
      poseStack.translate(vec.x - vec2.x, vec.y - vec2.y, vec.z - vec2.z);
      poseStack.mulPose(client.gameRenderer.getMainCamera().rotation());
      poseStack.scale(-0.025F * var3, -0.025F * var3, 0.025F * var3);
      WorldTextRenderer.draw(poseStack, text2, -client.font.width(text2) / 2.0F, 0.0F, var2);
   }
}
